package dev.immersive_munitions.book;

import net.minecraft.ChatFormatting;
import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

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
        if (!level.isClientSide) {
            int locked = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;   // 40: the offhand slot
            BookIndex index = BookIndex.of(level, book.getOrDefault(ModBlueprintBook.CONTENTS.get(), BookContents.EMPTY));
            player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                    new BlueprintBookMenu(id, inventory, new HeldBook(book, p), index, locked), book.getHoverName()),
                    buf -> index.write(buf));
        }
        return InteractionResultHolder.sidedSuccess(book, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int held = stack.getOrDefault(ModBlueprintBook.CONTENTS.get(), BookContents.EMPTY).count();
        tooltip.add(Component.translatable("tooltip.immersive_munitions.blueprint_book", held).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.immersive_munitions.blueprint_book.place").withStyle(ChatFormatting.DARK_GRAY));
    }
}
