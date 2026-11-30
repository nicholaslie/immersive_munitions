package dev.immersive_munitions.crafting;

import blusunrize.immersiveengineering.api.crafting.FluidTagInput;
import blusunrize.immersiveengineering.api.crafting.IERecipeSerializer;
import blusunrize.immersiveengineering.api.crafting.IngredientWithSize;
import blusunrize.immersiveengineering.api.crafting.MultiblockRecipe;
import blusunrize.immersiveengineering.api.crafting.cache.CachedRecipeList;
import dev.immersive_munitions.ServerConfig;
import dev.immersive_munitions.registry.ModRecipes;
import dev.immersive_munitions.tacz.TaczAmmoStacks;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.Nullable;
import java.util.List;

/** Ammo assembler recipe: one casing, filled with gunpowder, then pressed together with a projectile. */
public class AmmoAssemblyRecipe extends MultiblockRecipe {
    public static final CachedRecipeList<AmmoAssemblyRecipe> RECIPES = new CachedRecipeList<>(ModRecipes.AMMO_ASSEMBLY);

    public final IngredientWithSize casing;
    public final IngredientWithSize projectile;
    public final IngredientWithSize gunpowder;
    public final String ammoId;
    public final int count;
    // Don't draw the projectile on the casing between feeder and press (shotshells: the shot goes inside the hull)
    public final boolean hideProjectile;
    private final int time;
    private final int energy;

    public AmmoAssemblyRecipe(ResourceLocation id, IngredientWithSize casing, IngredientWithSize projectile,
                              IngredientWithSize gunpowder, String ammoId, int count, int time, int energy,
                              boolean hideProjectile) {
        super(Lazy.of(() -> output(ammoId, count)), ModRecipes.AMMO_ASSEMBLY, id);
        this.casing = casing;
        this.projectile = projectile;
        this.gunpowder = gunpowder;
        this.ammoId = ammoId;
        this.count = count;
        this.time = time;
        this.energy = energy;
        this.hideProjectile = hideProjectile;

        setInputListWithSizes(List.of(casing, projectile, gunpowder));
        outputList = Lazy.of(() -> NonNullList.of(ItemStack.EMPTY, output(ammoId, count)));
        fluidInputList = List.<FluidTagInput>of();
        fluidOutputList = List.<FluidStack>of();
    }

    /**
     * What a recipe makes: a TaCZ round by ammo id ("9mm", or with a namespace, "immersive_armorer:20mm"), or with
     * "item:" an item of its own (Zero Contact's ammo variants, "item:zerocontact:9x19ap").
     */
    public static ItemStack output(String ammoId, int count) {
        if (!ammoId.startsWith(ITEM)) return TaczAmmoStacks.create(ammoId, count);
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ammoId.substring(ITEM.length())));
        if (item == null || item == net.minecraft.world.item.Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = item.getDefaultInstance();
        stack.setCount(count);
        return stack;
    }

    private static final String ITEM = "item:";

    /**
     * The recipe for a casing, picked by the projectile loaded in the assembler: a caliber's casing goes into several
     * recipes (the plain round and Zero Contact's variants), told apart by their projectile. With no match (or none
     * loaded) the plain round's, the one that makes TaCZ ammo.
     */
    @Nullable
    public static AmmoAssemblyRecipe findForCasing(Level level, ItemStack casingStack, ItemStack loadedProjectile) {
        if (casingStack.isEmpty()) return null;
        AmmoAssemblyRecipe fallback = null;
        for (AmmoAssemblyRecipe recipe : RECIPES.getRecipes(level)) {
            if (!recipe.casing.test(casingStack)) continue;
            if (!loadedProjectile.isEmpty() && recipe.projectile.testIgnoringSize(loadedProjectile)) return recipe;
            if (fallback == null || (fallback.ammoId.startsWith(ITEM) && !recipe.ammoId.startsWith(ITEM)))
                fallback = recipe;
        }
        return fallback;
    }

    @Override
    public int getTotalProcessTime() {
        // the per-world speed and power settings (ServerConfig), as written until a world's config has loaded
        return ServerConfig.SPEC.isLoaded() ? (int) Math.max(1, time * ServerConfig.ASSEMBLER_TIME.get()) : time;
    }

    @Override
    public int getTotalProcessEnergy() {
        return ServerConfig.SPEC.isLoaded() ? (int) Math.max(1, energy * ServerConfig.ASSEMBLER_ENERGY.get()) : energy;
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
