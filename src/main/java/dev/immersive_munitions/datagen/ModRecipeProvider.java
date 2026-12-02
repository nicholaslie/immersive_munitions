package dev.immersive_munitions.datagen;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import blusunrize.immersiveengineering.api.crafting.BottlingMachineRecipe;
import blusunrize.immersiveengineering.api.crafting.IngredientWithSize;
import blusunrize.immersiveengineering.api.crafting.MetalPressRecipe;
import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import blusunrize.immersiveengineering.api.crafting.TagOutput;
import blusunrize.immersiveengineering.api.crafting.TagOutputList;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import com.mojang.datafixers.util.Either;
import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.compat.ZeroContactCompat;
import dev.immersive_munitions.crafting.AmmoAssemblyRecipe;
import dev.immersive_munitions.registry.AmmoComponentItems;
import dev.immersive_munitions.registry.ModBlocks;
import dev.immersive_munitions.registry.ModBlueprintBook;
import dev.immersive_munitions.registry.ModItems;
import dev.immersive_munitions.registry.ModReloadingPress;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Every recipe the mod adds (runData). Recipes are built as the game's own recipe objects (vanilla's, IE's and the
 * Ammunition Assembler's) and written by their codecs, so an unknown item or a malformed recipe fails here, not in game.
 *
 *   - Metal Press: each caliber's mold presses one brass ingot (aluminium for the 40mm) into that caliber's casings,
 *     how many by size (SIZES)
 *   - crafting: the same by hand before there's power, the Engineer's Hammer + the mold + the ingot, both kept, for
 *     half the casings (HAMMER_DIVISOR)
 *   - crafting: each mold from 3 steel plates, a wire cutter (damaged, kept) and one of its caliber's projectiles,
 *     which picks the mold
 *   - Engineer's Workbench, projectile blueprints: each caliber's projectiles assembled like real bullets, a lead core
 *     (IE's lead wire) in a copper jacket (a copper plate); PROJECTILES below
 *   - crafting: each blueprint itself, IE's Molds blueprint pattern (blue dye, paper) with copper plates on top, in a
 *     different arrangement per gun type
 *   - the Ammunition Assembler's recipes, Zero Contact's ammo variants, the Immersive Armorer's ammo, the RPG-7's
 *     parts, zinc and brass, the Sphalerite vein, the Turret Press and the Blueprint Binder
 *
 * IE's workbench only has room for about 12 recipes per blueprint (20 dynamic slots: the blueprint, 6 inputs, the
 * outputs; more than that shifts the slot ids and crashes the client), so projectiles are split by gun type and each
 * blueprint must stay at 12 or fewer; generation fails if one doesn't.
 */
public class ModRecipeProvider extends RecipeProvider {
    static final String MOD = ImmersiveMunitions.MODID;
    static final int PRESS_ENERGY = 2400;    // IE's own press recipes
    static final int MAX_PER_BLUEPRINT = 12; // IE's workbench limit (see above)
    static final int HAMMER_DIVISOR = 2;     // hammer + mold at the crafting table makes half the press's casings

    // Casings always cost one ingot in the press, and how many it makes goes by size (SIZES: pistol 16, rifle 8,
    // .50 BMG 4); a workbench craft makes the same number of that caliber's projectiles, so one press keeps pace with
    // one workbench. The cost of a batch goes by caliber class. The Ammunition Assembler uses one of each per round

    // Casings not pressed from brass: the 40mm grenade's case is aluminium, like real 40x46mm grenade cartridges
    static final Map<String, String> CASING_METAL = Map.of("40mm", "c:ingots/aluminum");

    // A caliber class: casings pressed from one brass (or aluminium) ingot (and projectiles per craft), and the copper
    // plates (jackets) and lead wires (cores) a batch of projectiles takes (IE presses 1 lead ingot into 2 wires)
    record Size(int casings, int plates, int wires) {}
    static final Size PISTOL = new Size(16, 1, 1), MAGNUM = new Size(12, 1, 2), RIFLE = new Size(8, 2, 2),
            HEAVY_RIFLE = new Size(4, 2, 4), SHOTGUN = new Size(8, 0, 2), CANNON = new Size(4, 0, 0);
    static final Map<String, Size> SIZES = new LinkedHashMap<>();
    static {
        for (String c : new String[]{"9mm", "45acp", "357mag", "762x25", "22wmr", "57x28", "46x30"}) SIZES.put(c, PISTOL);
        for (String c : new String[]{"50ae", "500mag", "454_casul"}) SIZES.put(c, MAGNUM);
        for (String c : new String[]{"556x45", "545x39", "762x39", "300blk", "58x42", "308", "762x54", "68x51fury",
                "792x57", "30_06", "45_70", "ap_ammo"}) SIZES.put(c, RIFLE);
        for (String c : new String[]{"338", "50bmg"}) SIZES.put(c, HEAVY_RIFLE);
        SIZES.put("12g", SHOTGUN);
        for (String c : new String[]{"40mm", "20mm"}) SIZES.put(c, CANNON);
    }

    // Recipe inputs: a tag, or "item:<id>" for one item, and a count
    record Part(String tag, int count) {
        IngredientWithSize sized() { return new IngredientWithSize(ingredient(tag), count); }
    }
    record Projectile(List<Part> inputs, int count) {}
    /** A caliber's jackets: its class's plates of the given metal. */
    static Part jackets(String caliber, String metal) { return new Part("c:plates/" + metal, SIZES.get(caliber).plates()); }
    /** Projectiles per craft: as many as the caliber's casings from one ingot. */
    static int batch(String caliber) { return SIZES.get(caliber).casings(); }
    static Projectile jacketed(String c) {
        return new Projectile(List.of(jackets(c, "copper"), new Part("c:wires/lead", SIZES.get(c).wires())), batch(c));
    }
    static final Map<String, Projectile> PROJECTILES = new LinkedHashMap<>();
    static {
        for (String c : SIZES.keySet()) if (!List.of("ap_ammo", "12g", "40mm", "20mm").contains(c)) PROJECTILES.put(c, jacketed(c));
        // armor-piercing: a hardened steel core (IE's steel wire) in the copper jacket, in place of lead
        PROJECTILES.put("ap_ammo", new Projectile(List.of(jackets("ap_ammo", "copper"), new Part("c:wires/steel", 2)), batch("ap_ammo")));
        // 20mm cannon shell: a steel body with a copper driving band, filled with high explosive (gunpowder)
        PROJECTILES.put("20mm", new Projectile(List.of(new Part("c:plates/steel", 1), new Part("c:plates/copper", 1),
                new Part("c:gunpowders", 1)), batch("20mm")));
        PROJECTILES.put("12g", new Projectile(List.of(new Part("c:wires/lead", 2)), batch("12g")));       // bare lead shot
        // 40mm HEDP warhead, like the M433: a steel body (fragments), a copper shaped-charge liner, and a mechanical
        // impact fuze (IE's Iron Mechanical Component), filled with high explosive (gunpowder). The Ammunition
        // Assembler's gunpowder is the propellant in the case
        PROJECTILES.put("40mm", new Projectile(List.of(new Part("c:plates/steel", 1), new Part("c:plates/copper", 1),
                new Part("item:immersiveengineering:component_iron", 1), new Part("c:gunpowders", 1)), batch("40mm")));
    }

    // Projectile blueprints ("<name>_projectiles"): the calibers on each, and the top crafting row of the blueprint
    // (B = copper plate). The Immersive Armorer's cartridges sit with their gun type (their recipes go without the pack);
    // AP Ammo is on heavy only to keep the rifle blueprint below the limit. Heavy also has the RPG-7's parts (rpgParts),
    // so it's checked with them
    record GunType(String name, String topRow, List<String> calibers) {}
    static final List<GunType> GUN_TYPES = List.of(
            new GunType("pistol", " B ", List.of("9mm", "45acp", "357mag", "762x25", "22wmr", "57x28", "46x30", "50ae", "500mag",
                    "454_casul")),
            new GunType("rifle", "B B", List.of("556x45", "545x39", "762x39", "300blk", "58x42", "308", "762x54",
                    "68x51fury", "792x57", "30_06", "45_70")),
            new GunType("heavy", "BBB", List.of("338", "50bmg", "12g", "40mm", "20mm", "ap_ammo")));
    static final String HEAVY = "heavy_projectiles";
    static final int RPG_PARTS = 2;

    private RecipeOutput out;

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        this.out = output;
        casingsAndProjectiles();
        assemblerRecipes();
        armorerAmmo();
        rpgParts();
        zeroContact();
        zincAndBrass();
        machinesAndTools();
    }

    // ---- casings, molds, projectiles and their blueprints ----

    private void casingsAndProjectiles() {
        for (Map.Entry<String, Size> e : SIZES.entrySet()) {
            String c = e.getKey();
            String metal = CASING_METAL.getOrDefault(c, "c:ingots/brass");
            int casings = e.getValue().casings();
            save("metal_press/casing_" + c, new MetalPressRecipe(new TagOutput(item("empty_casing_" + c), casings),
                    new Part(metal, 1).sized(), item("mold_casing_" + c), PRESS_ENERGY));
            // by hand before there's power: the Engineer's Hammer forms the ingot over the mold, like IE's hammered
            // plates; both stay in the grid (the hammer takes damage, MoldItem keeps the mold), for half the press's casings
            save("crafting/hammer_casing_" + c, shapeless(new ItemStack(item("empty_casing_" + c), casings / HAMMER_DIVISOR),
                    ingredient("item:immersiveengineering:hammer"), Ingredient.of(item("mold_casing_" + c)), ingredient(metal)));
        }
        int molds = 0, projectiles = 0;
        for (GunType type : GUN_TYPES) {
            String category = type.name() + "_projectiles";
            int size = type.calibers().size() + (category.equals(HEAVY) ? RPG_PARTS : 0);
            if (size > MAX_PER_BLUEPRINT)
                throw new IllegalStateException(category + " has " + size + " recipes; IE's workbench fits " + MAX_PER_BLUEPRINT);
            for (String c : type.calibers()) {
                // the mold: 3 steel plates cut with the wire cutter (which takes damage and stays), shaped around one of
                // the caliber's projectiles, which says which mold it is
                Ingredient steelPlate = ingredient("c:plates/steel");
                save("crafting/mold_casing_" + c, shapeless(new ItemStack(item("mold_casing_" + c)), steelPlate, steelPlate,
                        steelPlate, ingredient("item:immersiveengineering:wirecutter"), Ingredient.of(item("projectile_" + c))));
                Projectile p = PROJECTILES.get(c);
                save("blueprint/projectile_" + c, blueprint(category, new ItemStack(item("projectile_" + c), p.count()), p.inputs()));
                molds++;
                projectiles++;
            }
            blueprintItem(category, type.topRow(), ingredient("c:plates/copper"));
        }
        if (molds != SIZES.size() || projectiles != PROJECTILES.size())
            throw new IllegalStateException("covered " + molds + " molds and " + projectiles + " projectiles, not " + SIZES.size());
    }

    /**
     * Each caliber's round in the Ammunition Assembler (and the Turret Press): its casing, its projectile and
     * gunpowder. TaCZ's calibers by bare ammo id, the Immersive Armorer's with its namespace.
     */
    private void assemblerRecipes() {
        for (String c : AmmoComponentItems.EMPTY_CASINGS.keySet()) {
            String ammo = AmmoComponentItems.ARMORER_CALIBERS.contains(c) ? AmmoComponentItems.ammoId(c).toString() : c;
            save("ammo_assembly/" + c, assembly(c, "projectile_" + c, ammo));
        }
    }

    private static AmmoAssemblyRecipe assembly(String caliber, String projectile, String ammo) {
        return new AmmoAssemblyRecipe(new IngredientWithSize(Ingredient.of(item("empty_casing_" + caliber))),
                new IngredientWithSize(Ingredient.of(item(projectile))), new Part("c:gunpowders", 1).sized(),
                ammo, 1, 60, 1200, false);
    }

    // ---- Zero Contact's ammo variants ----

    /*
     * Zero Contact's ammo variants (assets/immersive_munitions/zerocontact_variants.tsv, read by ZeroContactCompat): a
     * projectile each, on the "zerocontact_*" projectile blueprints (lead plates on top), built from the plain
     * caliber's projectile with what makes the variant (zcProjectile), and an Ammunition Assembler recipe that seats it
     * in the plain caliber's casing and makes the variant's item. Everything only loads with Zero Contact. The assembler
     * tells the variants of one casing apart by the projectile loaded in it.
     */
    static final String ZC = "zerocontact";
    // blueprint (the category's suffix, named after its calibers) -> calibers, at most 12 variants on each (kept at 11
    // or fewer, so Zero Contact can add one), and the top crafting row (B = lead plate)
    static final Map<String, List<String>> ZC_BLUEPRINTS = new LinkedHashMap<>();
    static {
        ZC_BLUEPRINTS.put("9mm_45acp", List.of("9mm", "45acp"));
        ZC_BLUEPRINTS.put("556_57", List.of("556x45", "57x28"));
        ZC_BLUEPRINTS.put("545_58", List.of("545x39", "58x42"));
        ZC_BLUEPRINTS.put("762", List.of("762x39", "762x54"));
        ZC_BLUEPRINTS.put("308_338", List.of("308", "338"));
        ZC_BLUEPRINTS.put("50bmg_12g_40mm", List.of("50bmg", "12g", "40mm"));
    }
    static final Map<String, String> ZC_TOP_ROWS = Map.of(
            "9mm_45acp", " B ", "556_57", "B B", "545_58", "BBB", "762", "B  ", "308_338", "BB ", "50bmg_12g_40mm", " BB");

    static final Part GLOWSTONE = new Part("c:dusts/glowstone", 1);        // tracer compound
    static final Part BLAZE = new Part("item:minecraft:blaze_powder", 1);  // incendiary
    static final Part STEEL_NUGGET = new Part("c:nuggets/steel", 1);
    static final Part LEAD_NUGGET = new Part("c:nuggets/lead", 1);
    static final Part COKE_DUST = new Part("c:dusts/coal_coke", 1);
    static Part lead(int n) { return new Part("c:wires/lead", n); }
    static Part steel(int n) { return new Part("c:wires/steel", n); }

    /**
     * A variant's projectile, a batch the size of its caliber's: its caliber class's jackets (copper, or the variant's
     * metal) and cores (lead wires, or steel), changed where the variant differs; tips, tracer and incendiary compounds
     * one per batch.
     */
    static Projectile zcProjectile(String caliber, String kind) {
        Size size = SIZES.get(caliber);
        int core = Math.max(1, size.wires()), yield = size.casings();
        Part copperJacket = jackets(caliber, "copper"), brassJacket = jackets(caliber, "brass"), steelJacket = jackets(caliber, "steel");
        Part steelRod = new Part("c:rods/steel", size.plates());
        return switch (kind) {
            // ball rounds: never the plain one's copper jacket, so each differs from TaCZ's default round
            case "gilding" -> new Projectile(List.of(brassJacket, lead(core)), yield);         // gilding metal jacket
            case "steel_jacket" -> new Projectile(List.of(steelJacket, lead(core)), yield);
            case "clad" -> new Projectile(List.of(steelJacket, new Part("c:plates/copper", 1), lead(core)), yield);   // copper-clad steel jacket
            // jacketed bullets: the plain one's copper jacket and lead core, changed where the variant differs
            case "ap" -> new Projectile(List.of(copperJacket, steel(core)), yield);              // steel core
            case "ap_rod" -> new Projectile(List.of(copperJacket, steelRod), yield);             // hardened steel penetrator
            case "carbide" -> new Projectile(List.of(copperJacket, steelRod, COKE_DUST), yield); // tungsten carbide stand-in
            case "steel_tip" -> new Projectile(List.of(copperJacket, lead(core), STEEL_NUGGET), yield);   // M855: steel tip on lead
            case "epr" -> new Projectile(List.of(new Part("c:plates/copper", size.plates() + 1), STEEL_NUGGET), yield);   // copper slug, steel tip
            case "steel_tip_tracer" -> new Projectile(List.of(copperJacket, lead(core), STEEL_NUGGET, GLOWSTONE), yield);
            case "softpoint" -> new Projectile(List.of(copperJacket, lead(core), LEAD_NUGGET), yield);   // exposed lead nose
            case "steel_hollow" -> new Projectile(List.of(steelJacket, lead(core + 1)), yield);
            case "tracer" -> new Projectile(List.of(copperJacket, lead(core), GLOWSTONE), yield);
            case "ap_tracer" -> new Projectile(List.of(copperJacket, steel(core), GLOWSTONE), yield);
            case "api_t" -> new Projectile(List.of(copperJacket, steel(core), BLAZE, GLOWSTONE), yield);
            case "expanding", "subsonic" -> new Projectile(List.of(copperJacket, lead(core + 1)), yield);   // heavier lead
            case "solid" -> new Projectile(List.of(new Part("c:plates/copper", size.plates() + 1)), yield);   // monolithic copper
            // 12 gauge: a solid lead slug; steel darts; magnesium (aluminium dust stands in) and incendiary pellets
            case "slug" -> new Projectile(List.of(lead(4)), yield);
            case "flechette" -> new Projectile(List.of(steel(2)), yield);
            case "dragons_breath" -> new Projectile(List.of(new Part("c:dusts/aluminum", 2), BLAZE), yield);
            // 40mm: the plain warhead's steel body and fuze, filled with an incendiary or smoke (sulfur) charge
            case "grenade_incendiary" -> new Projectile(List.of(new Part("c:plates/steel", 1),
                    new Part("item:immersiveengineering:component_iron", 1), BLAZE, new Part("c:gunpowders", 1)), yield);
            case "grenade_smoke" -> new Projectile(List.of(new Part("c:plates/aluminum", 1),
                    new Part("item:immersiveengineering:component_iron", 1), new Part("c:dusts/sulfur", 2)), yield);
            default -> throw new IllegalArgumentException("unknown Zero Contact projectile kind " + kind);
        };
    }

    private void zeroContact() {
        ICondition loaded = new ModLoadedCondition(ZC);
        Map<String, String> blueprintOf = new LinkedHashMap<>();
        ZC_BLUEPRINTS.forEach((bp, cals) -> cals.forEach(c -> blueprintOf.put(c, bp)));
        Map<String, Integer> perBlueprint = new LinkedHashMap<>();
        for (ZeroContactCompat.Variant v : ZeroContactCompat.VARIANTS) {
            String bp = blueprintOf.get(v.caliber());
            if (bp == null) throw new IllegalStateException("no Zero Contact blueprint for " + v.caliber());
            perBlueprint.merge(bp, 1, Integer::sum);
            Projectile p = zcProjectile(v.caliber(), v.kind());
            save("blueprint/zerocontact/projectile_" + v.id(),
                    blueprint(ZC + "_" + bp, new ItemStack(item("projectile_" + v.id()), p.count()), p.inputs()), loaded);
            save("ammo_assembly/zerocontact/" + v.id(), assembly(v.caliber(), "projectile_" + v.id(), "item:" + ZC + ":" + v.id()), loaded);
        }
        for (Map.Entry<String, Integer> e : perBlueprint.entrySet()) {
            if (e.getValue() > MAX_PER_BLUEPRINT)
                throw new IllegalStateException(e.getKey() + " has " + e.getValue() + " variants; IE's workbench fits " + MAX_PER_BLUEPRINT);
            blueprintItem(ZC + "_" + e.getKey(), ZC_TOP_ROWS.get(e.getKey()), ingredient("c:plates/lead"), loaded);
        }
    }

    // ---- the Immersive Armorer's ammo that isn't a cartridge ----

    /*
     * Made in IE's machines (all automatable: the Metal Press, the Bottling Machine, and blueprints, which IE's
     * Automated Engineer's Workbench crafts too). RemovedRecipes switches the pack's own gun smith recipes off, and
     * without the pack drops these too.
     *   - cut steel rods (railgun): a steel rod cut down in the Metal Press with IE's rod mold, 4 per rod
     *   - capacitor cells (rail pistols, rail SMG, plasma gun): Engineer's Workbench, on the "energy_cells" blueprint
     *     (shown as Special Ammunition; an electron tube on top): an aluminium can (plate) wound with wire at one of
     *     IE's three voltages, copper (low), electrum (medium, with an electronic component) or steel (high, with a
     *     vacuum tube), charged with redstone
     *   - flammable chemical (chemical thrower): an empty fuel canister (2 aluminium plates and a steel cap, on the
     *     same blueprint) filled in the Bottling Machine. Better fuels take less per canister; Immersive Petroleum's
     *     napalm, gasoline and diesel only load with that mod
     */
    static final String ARMORER = "immersive_armorer";
    static final String CELLS_BLUEPRINT = "energy_cells";
    record Cell(String id, List<Part> inputs, int count) {}
    static final Part CAN = new Part("c:plates/aluminum", 1);
    static final List<Cell> CELLS = List.of(
            new Cell("burst_capacitor", List.of(CAN, new Part("c:wires/copper", 2), new Part("c:dusts/redstone", 2)), 4),
            new Cell("stream_capacitor", List.of(CAN, new Part("c:wires/electrum", 2),
                    new Part("item:immersiveengineering:component_electronic", 1), new Part("c:dusts/redstone", 2)), 4),
            new Cell("high_power_capacitor", List.of(CAN, new Part("c:wires/steel", 2),
                    new Part("item:immersiveengineering:electron_tube", 1), new Part("c:dusts/redstone", 3)), 2));
    record Fuel(String tag, int perCanister, String mod) {}
    static final List<Fuel> CHEMICAL_FUELS = List.of(
            new Fuel("napalm", 50, "immersivepetroleum"), new Fuel("gasoline", 100, "immersivepetroleum"),
            new Fuel("diesel", 125, "immersivepetroleum"), new Fuel("biodiesel", 125, null),
            new Fuel("ethanol", 200, null), new Fuel("creosote", 250, null));

    /**
     * TaCZ ammo with the pack's ammo id, and nothing else: TaczAmmoStacks would also stamp the stack size it reads from
     * the loaded gun packs, which aren't loaded here, so the result would wrongly stack to 1.
     */
    private static ItemStack armorerAmmo(String id, int count) {
        CompoundTag tag = new CompoundTag();
        tag.putString("AmmoId", ARMORER + ":" + id);
        ItemStack stack = new ItemStack(registered("tacz:ammo"), count);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private void armorerAmmo() {
        save("metal_press/cut_steel_rod", new MetalPressRecipe(new TagOutput(Either.right(armorerAmmo("cut_steel_rod", 4))),
                new Part("c:rods/steel", 1).sized(), registered("immersiveengineering:mold_rod"), PRESS_ENERGY));
        for (Cell cell : CELLS)
            save("blueprint/" + cell.id(), blueprint(CELLS_BLUEPRINT, armorerAmmo(cell.id(), cell.count()), cell.inputs()));
        // the empty fuel canister: an aluminium body and a steel cap, 4 at a time
        save("blueprint/empty_fuel_canister", blueprint(CELLS_BLUEPRINT, new ItemStack(item("empty_fuel_canister"), 4),
                List.of(new Part("c:plates/aluminum", 2), new Part("c:plates/steel", 1))));
        blueprintItem(CELLS_BLUEPRINT, " B ", ingredient("item:immersiveengineering:electron_tube"));
        for (Fuel fuel : CHEMICAL_FUELS) {
            BottlingMachineRecipe recipe = new BottlingMachineRecipe(
                    new TagOutputList(new TagOutput(Either.right(armorerAmmo("chemical", 1)))),
                    new IngredientWithSize(Ingredient.of(item("empty_fuel_canister"))),
                    SizedFluidIngredient.of(FluidTags.create(ResourceLocation.fromNamespaceAndPath("c", fuel.tag())), fuel.perCanister()));
            if (fuel.mod() == null) save("bottling/chemical_from_" + fuel.tag(), recipe);
            else save("bottling/chemical_from_" + fuel.tag(), recipe, new ModLoadedCondition(fuel.mod()));
        }
    }

    // ---- the RPG-7's parts ----

    /*
     * TaCZ's RPG-7 round, built like a cartridge: the booster tube (a paper tube with a steel base, nozzle and folded
     * fins) is the casing and the rocket (a steel body and motor, a copper shaped-charge liner, a mechanical impact
     * fuze and its sustainer charge) the projectile, both on the heavy projectiles blueprint; the Ammunition
     * Assembler fills the booster with gunpowder and seats the rocket.
     */
    private void rpgParts() {
        save("blueprint/empty_casing_rpg_rocket", blueprint(HEAVY, new ItemStack(item("empty_casing_rpg_rocket"), 2),
                List.of(new Part("c:paper", 3), new Part("c:plates/steel", 1))));
        save("blueprint/projectile_rpg_rocket", blueprint(HEAVY, new ItemStack(item("projectile_rpg_rocket")),
                List.of(new Part("c:plates/steel", 2), new Part("c:plates/copper", 1),
                        new Part("item:immersiveengineering:component_iron", 1), new Part("c:gunpowders", 1))));
    }

    // ---- zinc and brass ----

    /*
     * Storage blocks, nuggets and smelting. Our zinc steps aside for Create and Immersive Geology, our brass for Create
     * (MaterialCompat hides the same items), so these recipes switch off with them; smelting zinc dust, which Create
     * lacks, gives Create's ingot instead (ForeignRecipes, since Create's ingot isn't registered here).
     */
    static final ICondition[] WITHOUT_CREATE_OR_IG = {notLoaded("create"), notLoaded("immersivegeology")};
    static final Map<String, ICondition[]> HIDDEN_WITH = Map.of(
            "zinc", WITHOUT_CREATE_OR_IG, "brass", new ICondition[]{notLoaded("create")});

    private void zincAndBrass() {
        for (String m : List.of("zinc", "brass")) {
            ICondition[] c = HIDDEN_WITH.get(m);
            save(m + "_block_from_ingots", nineToOne(item(m + "_block"), item(m + "_ingot")), c);
            save(m + "_ingot_from_block", oneToNine(item(m + "_ingot"), item(m + "_block")), c);
            save(m + "_ingot_from_nuggets", nineToOne(item(m + "_ingot"), item(m + "_nugget")), c);
            save(m + "_nugget_from_ingot", oneToNine(item(m + "_nugget"), item(m + "_ingot")), c);
        }
        save("raw_zinc_block_from_raw_zinc", nineToOne(ModBlocks.RAW_ZINC_BLOCK.get(), ModItems.RAW_ZINC.get()), WITHOUT_CREATE_OR_IG);
        save("raw_zinc_from_raw_zinc_block", oneToNine(ModItems.RAW_ZINC.get(), ModBlocks.RAW_ZINC_BLOCK.get()), WITHOUT_CREATE_OR_IG);
        ItemStack ingot = new ItemStack(ModItems.ZINC_INGOT.get());
        for (String src : List.of("zinc_ore", "deepslate_zinc_ore", "raw_zinc", "zinc_dust")) {
            Ingredient in = Ingredient.of(item(src));
            save("zinc_ingot_from_smelting_" + src, new SmeltingRecipe("zinc_ingot", CookingBookCategory.MISC, in, ingot, 0.7f, 200), WITHOUT_CREATE_OR_IG);
            save("zinc_ingot_from_blasting_" + src, new BlastingRecipe("zinc_ingot", CookingBookCategory.MISC, in, ingot, 0.7f, 100), WITHOUT_CREATE_OR_IG);
        }
    }

    // ---- the Sphalerite vein, the Turret Press and the Blueprint Binder ----

    private void machinesAndTools() {
        // Sphalerite, a zinc vein for IE's Excavator (Immersive Geology has its own zinc). As common as IE's galena
        // (lead): weight 20 here, 15 on 1.20.1, since IE's own weights differ between the versions
        StackWithChance[] ores = {chance("c:ores/zinc", 0.5f), chance("c:ores/lead", 0.25f), chance("c:dusts/sulfur", 0.15f),
                chance("c:ores/silver", 0.1f)};
        StackWithChance[] spoils = {new StackWithChance(new ItemStack(Items.GRAVEL), 0.2f),
                new StackWithChance(new ItemStack(Items.COBBLESTONE), 0.5f), new StackWithChance(new ItemStack(Items.COBBLED_DEEPSLATE), 0.3f)};
        save("mineral/sphalerite", new MineralMix(List.of(ores), List.of(spoils), 20, 0.05f,
                List.of(new MineralMix.BiomeTagPredicate(BiomeTags.IS_OVERWORLD)), Blocks.STONE), notLoaded("immersivegeology"));

        Map<Character, Ingredient> key = new LinkedHashMap<>();
        key.put('I', ingredient("c:ingots/steel"));
        key.put('G', ingredient("c:glass_blocks"));
        key.put('R', ingredient("c:rods/steel"));
        key.put('C', ingredient("item:immersiveengineering:component_steel"));
        key.put('W', ingredient("immersiveengineering:treated_wood_slab"));
        save("crafting/reloading_press", shaped(new ItemStack(ModReloadingPress.ITEM.get()), key, "IGI", "RCR", "WWW"));

        save("crafting/blueprint_book", shapeless(new ItemStack(ModBlueprintBook.ITEM.get()),
                Ingredient.of(Items.BOOK), ingredient("c:dyes/blue"), Ingredient.of(Items.PAPER), ingredient("c:plates/steel")));
    }

    // ---- recipe helpers ----

    private static BlueprintCraftingRecipe blueprint(String category, ItemStack result, List<Part> inputs) {
        return new BlueprintCraftingRecipe(category, new TagOutput(Either.right(result)), inputs.stream().map(Part::sized).toList());
    }

    /** The blueprint item for a category, IE's Molds blueprint pattern with the category's top row of B. */
    private void blueprintItem(String category, String topRow, Ingredient top, ICondition... conditions) {
        Map<Character, Ingredient> key = new LinkedHashMap<>();
        key.put('B', top);
        key.put('d', ingredient("c:dyes/blue"));
        key.put('p', ingredient("c:paper"));
        save("crafting/blueprint_" + category, shaped(BlueprintCraftingRecipe.getTypedBlueprint(category), key, topRow, "ddd", "ppp"), conditions);
    }

    private static ShapedRecipe shaped(ItemStack result, Map<Character, Ingredient> key, String... pattern) {
        return new ShapedRecipe("", CraftingBookCategory.MISC, ShapedRecipePattern.of(key, pattern), result, true);
    }

    private static ShapelessRecipe shapeless(ItemStack result, Ingredient... ingredients) {
        return new ShapelessRecipe("", CraftingBookCategory.MISC, result, NonNullList.of(Ingredient.EMPTY, ingredients));
    }

    private static ShapedRecipe nineToOne(ItemLike result, ItemLike from) {
        return shaped(new ItemStack(result), Map.of('#', Ingredient.of(from)), "###", "###", "###");
    }

    private static ShapelessRecipe oneToNine(ItemLike result, ItemLike from) {
        return shapeless(new ItemStack(result, 9), Ingredient.of(from));
    }

    private static StackWithChance chance(String tag, float chance) {
        return new StackWithChance(new TagOutput(Either.left(new IngredientWithSize(ingredient(tag)))), chance);
    }

    /** "c:plates/copper" for an item tag, "item:<id>" for one item. */
    static Ingredient ingredient(String id) {
        if (id.startsWith("item:")) return Ingredient.of(registered(id.substring(5)));
        return Ingredient.of(ItemTags.create(ResourceLocation.parse(id)));
    }

    /** One of this mod's items or blocks by id. */
    static Item item(String id) {
        return registered(MOD + ":" + id);
    }

    static Item registered(String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item == Items.AIR) throw new IllegalStateException("no item " + id);
        return item;
    }

    static ICondition notLoaded(String mod) {
        return new NotCondition(new ModLoadedCondition(mod));
    }

    private void save(String path, Recipe<?> recipe, ICondition... conditions) {
        out.accept(ResourceLocation.fromNamespaceAndPath(MOD, path), recipe, null, conditions);
    }
}
