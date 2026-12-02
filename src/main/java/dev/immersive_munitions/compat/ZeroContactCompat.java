package dev.immersive_munitions.compat;

import blusunrize.immersiveengineering.api.IEApiDataComponents;
import blusunrize.immersiveengineering.common.register.IEItems;
import dev.immersive_munitions.Config;
import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.AmmoComponentItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Support for Zero Contact (a TaCZ addon; code GPLv3, assets All Rights Reserved: none of its art is used). Each of its
 * ammo variants (zerocontact:9x19ap, a separate item over a TaCZ caliber) gets a projectile of its own
 * (immersive_munitions:projectile_9x19ap, on the "zerocontact_*" projectile blueprints), which the Ammunition
 * Assembler makes into that variant from the plain caliber's casing. The variants are listed in
 * assets/immersive_munitions/zerocontact_variants.tsv, which datagen (ModRecipeProvider) and the art scripts read too.
 *
 * Zero Contact crafts its ammo at its own Workbench from a list it loads at startup (not the RecipeManager), so
 * {@link #removeWorkbenchAmmo} filters that list. Its recipes for armour and gear stay.
 */
public final class ZeroContactCompat {
    public static final String MODID = "zerocontact";
    public static final String BLUEPRINT_PREFIX = "zerocontact_";

    /** One Zero Contact ammo variant: its id (the item's path), its TaCZ caliber, inventory label and projectile kind. */
    public record Variant(String id, String caliber, String label, String kind) {
        public ResourceLocation item() {
            return ResourceLocation.fromNamespaceAndPath(MODID, id);
        }
    }

    public static final List<Variant> VARIANTS = load();

    private static List<Variant> load() {
        String path = "/assets/" + ImmersiveMunitions.MODID + "/zerocontact_variants.tsv";
        List<Variant> out = new ArrayList<>();
        try (InputStream in = ZeroContactCompat.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing " + path);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                out.add(new Variant(f[0], f[1], f[2], f[3]));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Couldn't read " + path, e);
        }
        return Collections.unmodifiableList(out);
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MODID);
    }

    /** Whether Zero Contact is installed and our support for it is on (config zerocontact.enabled). */
    public static boolean enabled() {
        return loaded() && Config.ZERO_CONTACT_ENABLED.get();
    }

    /** One of Zero Contact's ammo variant items (what our Ammunition Assembler and Turret Press recipes make). */
    public static boolean isVariantRound(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return MODID.equals(id.getNamespace()) && VARIANTS.stream().anyMatch(v -> v.id().equals(id.getPath()));
    }

    private static Set<Item> items;

    /** Our projectiles for the variants. */
    public static Set<Item> items() {
        if (items == null) {
            Set<Item> set = new HashSet<>();
            AmmoComponentItems.ZERO_CONTACT_PROJECTILES.values().forEach(holder -> set.add(holder.get()));
            items = set;
        }
        return items;
    }

    /** Anything that only exists for Zero Contact: our variant projectiles and their blueprints. */
    public static boolean isZeroContactStack(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (items().contains(stack.getItem())) return true;
        if (stack.getItem() != IEItems.Misc.BLUEPRINT.asItem()) return false;
        String type = IEApiDataComponents.getBlueprintType(stack);
        return type != null && type.startsWith(BLUEPRINT_PREFIX);
    }

    /**
     * Drops the variants from Zero Contact's Workbench (config: recipes.remove_zerocontact_ammo_recipes), so they come
     * from the Ammunition Assembler. Zero Contact loads that list once, while its items register, into a public static
     * field of WorkBenchEntity; it's read on both sides, so this runs in common setup on both.
     */
    public static void removeWorkbenchAmmo() {
        if (!enabled() || !Config.REMOVE_ZERO_CONTACT_AMMO.get()) return;
        try {
            Field field = Class.forName("net.zerocontact.item.block.WorkBenchEntity").getField("recipeData");
            List<?> recipes = (List<?>) field.get(null);
            if (recipes == null) return;
            Set<String> variants = new HashSet<>();
            VARIANTS.forEach(v -> variants.add(v.item().toString()));
            Field gearId = null;
            List<Object> kept = new ArrayList<>();
            for (Object recipe : recipes) {
                if (gearId == null) gearId = recipe.getClass().getField("gearId");
                if (!variants.contains((String) gearId.get(recipe))) kept.add(recipe);
            }
            field.set(null, List.copyOf(kept));
            ImmersiveMunitions.LOGGER.info("Removed {} ammo recipes from Zero Contact's Workbench", recipes.size() - kept.size());
        } catch (ReflectiveOperationException | RuntimeException e) {
            ImmersiveMunitions.LOGGER.warn("Couldn't remove Zero Contact's Workbench ammo recipes", e);
        }
    }

    private ZeroContactCompat() {}
}
