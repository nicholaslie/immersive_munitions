package dev.immersive_munitions.registry;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A caliber's casing mold. In the Metal Press it's the press's mold; at the crafting table, with the Engineer's Hammer,
 * it forms casings by hand before there's power (datagen/ModRecipeProvider), and stays in the grid like the hammer.
 */
public class MoldItem extends Item {
    public MoldItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return stack.copyWithCount(1);
    }
}
