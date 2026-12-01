package dev.immersive_munitions.book;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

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

    @Mod.EventBusSubscriber(modid = ImmersiveMunitions.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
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
                BookIndex index = BookIndex.of(level, BookContents.of(book));
                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider((id, inventory, p) ->
                        new BlueprintBookMenu(id, inventory, new OnLectern(lectern, book), index, -1), book.getHoverName()),
                        index::write);
                player.awardStat(Stats.INTERACT_WITH_LECTERN);
            }
            succeed(event, level);
        }

        // a player who starts watching a chunk learns which of its lecterns hold a binder
        @SubscribeEvent
        public static void onChunkWatch(ChunkWatchEvent.Watch event) {
            for (BlockEntity be : event.getChunk().getBlockEntities().values())
                if (be instanceof LecternBlockEntity lectern && holdsBinder(lectern))
                    CHANNEL.send(PacketDistributor.PLAYER.with(event::getPlayer), new Message(be.getBlockPos(), true));
        }

        private static void succeed(PlayerInteractEvent.RightClickBlock event, Level level) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        }
    }

    private static void sync(Level level, BlockPos pos, boolean binder) {
        if (!level.isClientSide) CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), new Message(pos, binder));
    }

    // ---- The binder's blueprints while it's on the lectern ----

    /** The blueprints of a binder on a lectern, kept in the lectern's book stack. Valid while that binder is still there. */
    private record OnLectern(LecternBlockEntity lectern, ItemStack book) implements BlueprintStorage {
        @Override
        public BookContents contents() {
            return BookContents.of(book);
        }

        @Override
        public void setContents(BookContents contents) {
            BookContents.set(book, contents);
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

    private static final String PROTOCOL = "1";
    // accepted whatever the other side has, so a client or server without the mod still connects
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(ImmersiveMunitions.MODID, "lectern_binder"),
            () -> PROTOCOL, v -> true, v -> true);

    /** Tells a client whether the lectern at pos holds a binder; the client puts a plain binder there to draw. */
    public record Message(BlockPos pos, boolean binder) {
        void write(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeBoolean(binder);
        }

        static Message read(FriendlyByteBuf buf) {
            return new Message(buf.readBlockPos(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Client.apply(this)));
            context.get().setPacketHandled(true);
        }
    }

    // client-only: kept in its own class so the server never loads Minecraft's client classes
    private static final class Client {
        static void apply(Message message) {
            Level level = Minecraft.getInstance().level;
            if (level != null && level.getBlockEntity(message.pos()) instanceof LecternBlockEntity lectern)
                lectern.setBook(message.binder() ? new ItemStack(ModBlueprintBook.ITEM.get()) : ItemStack.EMPTY);
        }
    }

    @Mod.EventBusSubscriber(modid = ImmersiveMunitions.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Network {
        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent event) {
            CHANNEL.registerMessage(0, Message.class, Message::write, Message::read, Message::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        }
    }
}
