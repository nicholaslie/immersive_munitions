package dev.immersive_munitions.book;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.ModBlueprintBook;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The Blueprint Binder on a vanilla lectern. Right-clicking an empty lectern with the binder sets it there; right-clicking
 * the lectern then opens the binder's blueprints (not the lectern's book screen), and sneak-right-clicking with empty
 * hands takes it back. Breaking the lectern drops it, contents and all, as vanilla does with a book.
 * <p>
 * The vanilla lectern doesn't send its book to clients, so the server says which lecterns hold a binder (when one is set
 * down or taken, and when a player starts watching the chunk); client/LecternBinderRenderer then draws the open binder.
 */
public final class LecternBinder {
    private LecternBinder() {}

    public static boolean holdsBinder(LecternBlockEntity lectern) {
        return lectern.getBook().is(ModBlueprintBook.ITEM.get());
    }

    // ---- Interaction (game bus) ----

    @EventBusSubscriber(modid = ImmersiveMunitions.MODID, bus = EventBusSubscriber.Bus.GAME)
    public static final class Events {
        @SubscribeEvent
        public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
            Level level = event.getLevel();
            BlockPos pos = event.getPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof LecternBlock) || !(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern)) return;
            Player player = event.getEntity();

            if (!state.getValue(LecternBlock.HAS_BOOK)) {
                // set the binder down (and on the client, stop it being placed as a block on top)
                if (!event.getItemStack().is(ModBlueprintBook.ITEM.get())) return;
                if (LecternBlock.tryPlaceBook(player, level, pos, state, event.getItemStack()) && !level.isClientSide)
                    sync(level, pos, true);
                succeed(event, level);
                return;
            }
            if (!holdsBinder(lectern)) return;

            if (player.isSecondaryUseActive()) {
                // sneaking with something in hand uses the item, as with a book; with empty hands, take the binder back
                if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return;
                if (!level.isClientSide) {
                    ItemStack book = lectern.getBook();
                    lectern.setBook(ItemStack.EMPTY);
                    LecternBlock.resetBookState(player, level, pos, state, false);
                    player.setItemInHand(InteractionHand.MAIN_HAND, book);
                    level.playSound(null, pos, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0f, 1.2f);
                    sync(level, pos, false);
                }
            } else if (player instanceof ServerPlayer serverPlayer) {
                ItemStack book = lectern.getBook();
                BookIndex index = BookIndex.of(level, book.getOrDefault(ModBlueprintBook.CONTENTS.get(), BookContents.EMPTY));
                serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                        new BlueprintBookMenu(id, inventory, new OnLectern(lectern, book), index, -1), book.getHoverName()),
                        buf -> index.write(buf));
                player.awardStat(Stats.INTERACT_WITH_LECTERN);
            }
            succeed(event, level);
        }

        // a player who starts watching a chunk learns which of its lecterns hold a binder
        @SubscribeEvent
        public static void onChunkSent(ChunkWatchEvent.Sent event) {
            for (BlockEntity be : event.getChunk().getBlockEntities().values())
                if (be instanceof LecternBlockEntity lectern && holdsBinder(lectern))
                    PacketDistributor.sendToPlayer(event.getPlayer(), new Payload(be.getBlockPos(), true));
        }

        private static void succeed(PlayerInteractEvent.RightClickBlock event, Level level) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        }
    }

    private static void sync(Level level, BlockPos pos, boolean binder) {
        if (level instanceof ServerLevel server) PacketDistributor.sendToPlayersTrackingChunk(server, new ChunkPos(pos), new Payload(pos, binder));
    }

    // ---- The binder's blueprints while it's on the lectern ----

    /** The blueprints of a binder on a lectern, kept in the lectern's book stack. Valid while that binder is still there. */
    private record OnLectern(LecternBlockEntity lectern, ItemStack book) implements BlueprintStorage {
        @Override
        public BookContents contents() {
            return book.getOrDefault(ModBlueprintBook.CONTENTS.get(), BookContents.EMPTY);
        }

        @Override
        public void setContents(BookContents contents) {
            book.set(ModBlueprintBook.CONTENTS.get(), contents);
            lectern.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !lectern.isRemoved() && lectern.getBook() == book && Container.stillValidBlockEntity(lectern, player);
        }

        @Override
        public void startOpen(Player player) {
            if (player.level().isClientSide) return;
            player.level().playSound(null, lectern.getBlockPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    // ---- Sync ----

    /** Tells a client whether the lectern at pos holds a binder; the client puts a plain binder there to draw. */
    public record Payload(BlockPos pos, boolean binder) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "lectern_binder"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Payload::pos, ByteBufCodecs.BOOL, Payload::binder, Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    @EventBusSubscriber(modid = ImmersiveMunitions.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Network {
        @SubscribeEvent
        public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToClient(Payload.TYPE, Payload.CODEC, (payload, context) -> {
                if (context.player().level().getBlockEntity(payload.pos()) instanceof LecternBlockEntity lectern)
                    lectern.setBook(payload.binder() ? new ItemStack(ModBlueprintBook.ITEM.get()) : ItemStack.EMPTY);
            });
        }
    }
}
