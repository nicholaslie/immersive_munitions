package dev.immersive_munitions.crafting;

import blusunrize.immersiveengineering.api.crafting.IERecipeSerializer;
import blusunrize.immersiveengineering.api.crafting.IngredientWithSize;
import blusunrize.immersiveengineering.api.crafting.MultiblockRecipe;
import blusunrize.immersiveengineering.api.crafting.TagOutput;
import blusunrize.immersiveengineering.api.crafting.TagOutputList;
import blusunrize.immersiveengineering.api.crafting.cache.CachedRecipeList;
import dev.immersive_munitions.ServerConfig;
import dev.immersive_munitions.registry.ModRecipes;
import dev.immersive_munitions.tacz.TaczAmmoStacks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Ammo assembler recipe: one casing, filled with gunpowder, then pressed together with a projectile. */
public class AmmoAssemblyRecipe extends MultiblockRecipe {
    public static final CachedRecipeList<AmmoAssemblyRecipe> RECIPES = new CachedRecipeList<>(ModRecipes.AMMO_ASSEMBLY);
    // IE scales its machines' time and energy by config; the assembler has no such config, so it runs as written
    // the per-world speed and power settings (ServerConfig), 1 until a world's config has loaded
    private static final RecipeMultiplier AS_WRITTEN = new RecipeMultiplier(
            () -> ServerConfig.SPEC.isLoaded() ? ServerConfig.ASSEMBLER_TIME.get() : 1,
            () -> ServerConfig.SPEC.isLoaded() ? ServerConfig.ASSEMBLER_ENERGY.get() : 1);

    public final IngredientWithSize casing;
    public final IngredientWithSize projectile;
    public final IngredientWithSize gunpowder;
    public final String ammoId;
    public final int count;
    // Don't draw the projectile on the casing between feeder and press (shotshells: the shot goes inside the hull)
    public final boolean hideProjectile;

    public AmmoAssemblyRecipe(IngredientWithSize casing, IngredientWithSize projectile, IngredientWithSize gunpowder,
                              String ammoId, int count, int time, int energy, boolean hideProjectile) {
        super(new TagOutput(output(ammoId, count)), ModRecipes.AMMO_ASSEMBLY, time, energy, () -> AS_WRITTEN);
        this.casing = casing;
        this.projectile = projectile;
        this.gunpowder = gunpowder;
        this.ammoId = ammoId;
        this.count = count;
        this.hideProjectile = hideProjectile;

        setInputListWithSizes(List.of(casing, projectile, gunpowder));
        outputList = new TagOutputList(new TagOutput(output(ammoId, count)));
        fluidInputList = List.of();
        fluidOutputList = List.of();
    }

    /**
     * What a recipe makes: a TaCZ round by ammo id ("9mm", or with a namespace, "immersive_armorer:20mm"), or with
     * "item:" an item of its own (Zero Contact's ammo variants, "item:zerocontact:9x19ap").
     */
    public static ItemStack output(String ammoId, int count) {
        if (!ammoId.startsWith(ITEM)) return TaczAmmoStacks.create(ammoId, count);
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(ammoId.substring(ITEM.length())));
        return item == Items.AIR ? ItemStack.EMPTY : item.getDefaultInstance().copyWithCount(count);
    }

    private static final String ITEM = "item:";

    /**
     * The recipe for a casing, picked by the projectile loaded in the assembler: a caliber's casing goes into several
     * recipes (the plain round and Zero Contact's variants), told apart by their projectile. With no match (or none
     * loaded) the plain round's, the one that makes TaCZ ammo.
     */
    @Nullable
    public static RecipeHolder<AmmoAssemblyRecipe> findForCasing(Level level, ItemStack casingStack, ItemStack loadedProjectile) {
        if (casingStack.isEmpty()) return null;
        RecipeHolder<AmmoAssemblyRecipe> fallback = null;
        for (RecipeHolder<AmmoAssemblyRecipe> recipe : RECIPES.getRecipes(level)) {
            if (!recipe.value().casing.test(casingStack)) continue;
            if (!loadedProjectile.isEmpty() && recipe.value().projectile.testIgnoringSize(loadedProjectile)) return recipe;
            if (fallback == null || (fallback.value().ammoId.startsWith(ITEM) && !recipe.value().ammoId.startsWith(ITEM)))
                fallback = recipe;
        }
        return fallback;
    }

    @Override
    public int getMultipleProcessTicks() {
        return 0;
    }

    @Override
    protected IERecipeSerializer<AmmoAssemblyRecipe> getIESerializer() {
        return ModRecipes.AMMO_ASSEMBLY_SERIALIZER.get();
    }
}
