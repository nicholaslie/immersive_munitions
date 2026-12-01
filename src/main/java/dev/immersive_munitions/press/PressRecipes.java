package dev.immersive_munitions.press;

import dev.immersive_munitions.crafting.AmmoAssemblyRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** What the Reloading Press's slots take: any casing, projectile or gunpowder of an Ammunition Assembler recipe. */
final class PressRecipes {
    static boolean isCasing(Level level, ItemStack stack) {
        if (level == null) return true;   // still loading: trust what was saved
        for (RecipeHolder<AmmoAssemblyRecipe> r : AmmoAssemblyRecipe.RECIPES.getRecipes(level))
            if (r.value().casing.testIgnoringSize(stack)) return true;
        return false;
    }

    static boolean isProjectile(Level level, ItemStack stack) {
        if (level == null) return true;
        for (RecipeHolder<AmmoAssemblyRecipe> r : AmmoAssemblyRecipe.RECIPES.getRecipes(level))
            if (r.value().projectile.testIgnoringSize(stack)) return true;
        return false;
    }

    static boolean isGunpowder(Level level, ItemStack stack) {
        if (level == null) return true;
        for (RecipeHolder<AmmoAssemblyRecipe> r : AmmoAssemblyRecipe.RECIPES.getRecipes(level))
            if (r.value().gunpowder.testIgnoringSize(stack)) return true;
        return false;
    }

    private PressRecipes() {}
}
