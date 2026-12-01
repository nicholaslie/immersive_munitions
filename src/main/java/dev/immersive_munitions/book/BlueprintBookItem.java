package dev.immersive_munitions.book;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Blueprint Binder in hand: right-click opens its blueprints, sneak-right-click on a block sets it down there.
 * (Right-clicking a placed book opens that one: the block's own use comes first.)
 */
public class BlueprintBookItem extends BlockItem {
    public BlueprintBookItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isSecondaryUseActive()) return super.useOn(context);   // sneaking: place it
        return use(context.getLevel(), player, context.getHand()).getResult();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            int locked = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;   // 40: the offhand slot
            BookIndex index = BookIndex.of(level, BookContents.of(book));
            NetworkHooks.openScreen(server, new SimpleMenuProvider((id, inventory, p) ->
                    new BlueprintBookMenu(id, inventory, new HeldBook(book, p), index, locked), book.getHoverName()), index::write);
        }
        return InteractionResultHolder.sidedSuccess(book, level.isClientSide);
    }

    /** Clears the "open in hand" mark if the screen closed without saying so (a crash, a dropped connection). */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && HeldBook.isReading(stack)
                && !(entity instanceof Player player && player.containerMenu instanceof BlueprintBookMenu))
            stack.removeTagKey(HeldBook.READING);
    }

    /** Opening it or filing a blueprint changes its NBT; that shouldn't replay the hand's equip animation. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.immersive_munitions.blueprint_book", BookContents.of(stack).count()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.immersive_munitions.blueprint_book.place").withStyle(ChatFormatting.DARK_GRAY));
    }
}
