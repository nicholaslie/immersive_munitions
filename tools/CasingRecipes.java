import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * Writes the recipes that make cartridge parts, all IE data, no code:
 *   - metal press: each caliber's mold presses a brass ingot (forge:ingots/brass) into that caliber's casings, like
 *     IE's copper ingot to casings (the 40mm grenade's from aluminium, CASING_METAL); one ingot per press, the casings
 *     it makes by size (SIZES)
 *   - crafting: each mold from 3 steel plates, a wire cutter (damaged, kept) and one of its caliber's projectiles,
 *     which picks the mold
 *   - Engineer's Workbench, projectile blueprints: each caliber's projectiles assembled like real bullets, a lead core
 *     (IE's lead wire) in a copper jacket (a copper plate); 12 Gauge shot is bare lead wire, and the 40mm grenade's
 *     warhead a steel body, copper shaped-charge liner, mechanical fuze and explosive (gunpowder). PROJECTILES below
 *   - crafting: each blueprint itself, IE's Molds blueprint pattern (blue dye, paper) with copper plates on top, in a
 *     different arrangement per gun type
 *
 * IE's workbench only has room for about 12 recipes per blueprint (20 dynamic slots: the blueprint, 6 inputs, the
 * outputs; more than that shifts the slot ids and crashes the client), so projectiles are split by gun type and each
 * blueprint must stay at 12 or fewer.
 *
 *   java tools/CasingRecipes.java        (from the repo root)
 */
public class CasingRecipes {
    static final String MOD = "immersive_munitions";
    static final Path RECIPES = Path.of("src/main/resources/data/" + MOD + "/recipes");
    static final int PRESS_ENERGY = 2400;    // IE's own press recipes
    static final int MAX_PER_BLUEPRINT = 12; // IE's workbench limit (see above)

    // Casings always cost one ingot in the press, and how many it makes goes by size (SIZES: pistol 16, rifle 8,
    // .50 BMG 4); a workbench craft makes the same number of that caliber's projectiles, so one press keeps pace with
    // one workbench. The cost of a batch goes by caliber class. The Ammunition Assembler uses one of each per round

    // Casings not pressed from brass: the 40mm grenade's case is aluminium, like real 40x46mm grenade cartridges
    static final Map<String, String> CASING_METAL = Map.of("40mm", "forge:ingots/aluminum");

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
    static final Map<String, Integer> CASINGS = new LinkedHashMap<>();   // casings per ingot
    static {
        SIZES.forEach((c, s) -> CASINGS.put(c, s.casings()));
    }

    // Projectile recipes: inputs (a tag, or "item:<id>" for one item, and a count) and how many projectiles
    record Part(String tag, int count) {
        String json() {
            String ing = tag.startsWith("item:") ? "{\"item\": \"%s\"}".formatted(tag.substring(5)) : "{\"tag\": \"%s\"}".formatted(tag);
            return count == 1 ? ing : "{\"base_ingredient\": %s, \"count\": %d}".formatted(ing, count);
        }
    }
    record Projectile(List<Part> inputs, int count) {}
    /** A caliber's jackets: its class's copper plates. */
    static Part jackets(String caliber, String metal) { return new Part("forge:plates/" + metal, SIZES.get(caliber).plates()); }
    /** Projectiles per craft: as many as the caliber's casings from one ingot. */
    static int batch(String caliber) { return SIZES.get(caliber).casings(); }
    static Projectile jacketed(String c) {
        return new Projectile(List.of(jackets(c, "copper"), new Part("forge:wires/lead", SIZES.get(c).wires())), batch(c));
    }
    static final Map<String, Projectile> PROJECTILES = new LinkedHashMap<>();
    static {
        for (String c : SIZES.keySet()) if (!List.of("ap_ammo", "12g", "40mm", "20mm").contains(c)) PROJECTILES.put(c, jacketed(c));
        // armor-piercing: a hardened steel core (IE's steel wire) in the copper jacket, in place of lead
        PROJECTILES.put("ap_ammo", new Projectile(List.of(jackets("ap_ammo", "copper"), new Part("forge:wires/steel", 2)), batch("ap_ammo")));
        // 20mm cannon shell: a steel body with a copper driving band, filled with high explosive (gunpowder)
        PROJECTILES.put("20mm", new Projectile(List.of(new Part("forge:plates/steel", 1), new Part("forge:plates/copper", 1),
                new Part("forge:gunpowder", 1)), batch("20mm")));
        PROJECTILES.put("12g", new Projectile(List.of(new Part("forge:wires/lead", 2)), batch("12g")));       // bare lead shot
        // 40mm HEDP warhead, like the M433: a steel body (fragments), a copper shaped-charge liner, and a mechanical
        // impact fuze (IE's Iron Mechanical Component), filled with high explosive (gunpowder). The Ammunition
        // Assembler's gunpowder is the propellant in the case
        PROJECTILES.put("40mm", new Projectile(List.of(new Part("forge:plates/steel", 1), new Part("forge:plates/copper", 1),
                new Part("item:immersiveengineering:component_iron", 1), new Part("forge:gunpowder", 1)), batch("40mm")));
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

    public static void main(String[] args) throws IOException {
        int n = 0;
        // casings in the press
        for (Map.Entry<String, Integer> e : CASINGS.entrySet()) {
            String c = e.getKey();
            write("metal_press/casing_" + c, """
                    {
                      "type": "immersiveengineering:metal_press",
                      "input": %s,
                      "mold": "%s:mold_casing_%s",
                      "result": {"item": "%s:empty_casing_%s", "count": %d},
                      "energy": %d
                    }
                    """.formatted(new Part(CASING_METAL.getOrDefault(c, "forge:ingots/brass"), 1).json(), MOD, c, MOD, c, e.getValue(), PRESS_ENERGY));
            n++;
        }
        // the projectile blueprints, by gun type, and each caliber's mold
        int molds = 0, projectiles = 0;
        for (GunType type : GUN_TYPES) {
            String projectileCategory = type.name() + "_projectiles";
            int size = type.calibers().size() + (projectileCategory.equals(HEAVY) ? RPG_PARTS : 0);
            if (size > MAX_PER_BLUEPRINT)
                throw new IllegalStateException(projectileCategory + " has " + size + " recipes; IE's workbench fits " + MAX_PER_BLUEPRINT);
            for (String c : type.calibers()) {
                // the mold: 3 steel plates cut with the wire cutter (which takes damage and stays), shaped around one of
                // the caliber's projectiles, which says which mold it is
                write("crafting/mold_casing_" + c, """
                        {
                          "type": "minecraft:crafting_shapeless",
                          "category": "misc",
                          "ingredients": [
                            {"tag": "forge:plates/steel"},
                            {"tag": "forge:plates/steel"},
                            {"tag": "forge:plates/steel"},
                            {"item": "immersiveengineering:wirecutter"},
                            {"item": "%s:projectile_%s"}
                          ],
                          "result": {"item": "%s:mold_casing_%s", "count": 1}
                        }
                        """.formatted(MOD, c, MOD, c));
                Projectile p = PROJECTILES.get(c);
                List<String> inputs = new ArrayList<>();
                for (Part part : p.inputs())
                    inputs.add(part.json());
                write("blueprint/projectile_" + c, """
                        {
                          "type": "immersiveengineering:blueprint",
                          "category": "%s",
                          "inputs": [
                            %s
                          ],
                          "result": {"item": "%s:projectile_%s", "count": %d}
                        }
                        """.formatted(projectileCategory, String.join(",\n    ", inputs), MOD, c, p.count()));
                n += 2;
                molds++;
                projectiles++;
            }
            n += blueprintRecipe(projectileCategory, type.topRow(), "{\"tag\": \"forge:plates/copper\"}");
        }
        if (molds != CASINGS.size() || projectiles != PROJECTILES.size())
            throw new IllegalStateException("covered " + molds + " molds and " + projectiles + " projectiles, not " + CASINGS.size());
        n += armorerAmmo();
        n += rpgParts();
        n += zeroContact();
        n += handloading();
        System.out.println("wrote " + n + " recipes: " + CASINGS.size() + " calibers on " + GUN_TYPES.size()
                + " projectile blueprints, their molds, the RPG-7's parts, the Immersive Armorer ammo and Zero Contact's ammo variants on "
                + ZC_BLUEPRINTS.size() + " blueprints");
    }

    /*
     * Zero Contact's ammo variants (src/main/resources/assets/immersive_munitions/zerocontact_variants.tsv, also read
     * by compat/ZeroContactCompat): a projectile each, on the "zerocontact_*" projectile blueprints (lead plates on top),
     * built from the plain caliber's projectile with what makes the variant (ZC_KINDS), and an Ammunition Assembler
     * recipe that seats it in the plain caliber's casing and makes the variant's item. Everything only loads with
     * Zero Contact. The assembler tells the variants of one casing apart by the projectile loaded in it.
     */
    static final String ZC = "zerocontact";
    static final String ZC_CONDITION = """
              "conditions": [{"type": "forge:mod_loaded", "modid": "zerocontact"}],
            """;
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

    static final Part GLOWSTONE = new Part("forge:dusts/glowstone", 1);        // tracer compound
    static final Part BLAZE = new Part("item:minecraft:blaze_powder", 1);  // incendiary
    static final Part STEEL_NUGGET = new Part("forge:nuggets/steel", 1);
    static final Part LEAD_NUGGET = new Part("forge:nuggets/lead", 1);
    static final Part COKE_DUST = new Part("forge:dusts/coal_coke", 1);
    static Part lead(int n) { return new Part("forge:wires/lead", n); }
    static Part steel(int n) { return new Part("forge:wires/steel", n); }

    /**
     * A variant's projectile, a batch the size of its caliber's: its caliber class's jackets (copper, or the variant's metal) and cores
     * (lead wires, or steel), changed where the variant differs; tips, tracer and incendiary compounds one per batch.
     */
    static Projectile zcProjectile(String caliber, String kind) {
        Size size = SIZES.get(caliber);
        int core = Math.max(1, size.wires()), yield = size.casings();
        Part COPPER_JACKET = jackets(caliber, "copper"), BRASS_JACKET = jackets(caliber, "brass"), STEEL_JACKET = jackets(caliber, "steel");
        Part STEEL_ROD = new Part("forge:rods/steel", size.plates());
        return switch (kind) {
            // ball rounds: never the plain one's copper jacket, so each differs from TaCZ's default round
            case "gilding" -> new Projectile(List.of(BRASS_JACKET, lead(core)), yield);         // gilding metal jacket
            case "steel_jacket" -> new Projectile(List.of(STEEL_JACKET, lead(core)), yield);
            case "clad" -> new Projectile(List.of(STEEL_JACKET, new Part("forge:plates/copper", 1), lead(core)), yield);   // copper-clad steel jacket
            // jacketed bullets: the plain one's copper jacket and lead core, changed where the variant differs
            case "ap" -> new Projectile(List.of(COPPER_JACKET, steel(core)), yield);              // steel core
            case "ap_rod" -> new Projectile(List.of(COPPER_JACKET, STEEL_ROD), yield);            // hardened steel penetrator
            case "carbide" -> new Projectile(List.of(COPPER_JACKET, STEEL_ROD, COKE_DUST), yield);   // tungsten carbide stand-in
            case "steel_tip" -> new Projectile(List.of(COPPER_JACKET, lead(core), STEEL_NUGGET), yield);   // M855: steel tip on lead
            case "epr" -> new Projectile(List.of(new Part("forge:plates/copper", size.plates() + 1), STEEL_NUGGET), yield);   // copper slug, steel tip
            case "steel_tip_tracer" -> new Projectile(List.of(COPPER_JACKET, lead(core), STEEL_NUGGET, GLOWSTONE), yield);
            case "softpoint" -> new Projectile(List.of(COPPER_JACKET, lead(core), LEAD_NUGGET), yield);   // exposed lead nose
            case "steel_hollow" -> new Projectile(List.of(STEEL_JACKET, lead(core + 1)), yield);
            case "tracer" -> new Projectile(List.of(COPPER_JACKET, lead(core), GLOWSTONE), yield);
            case "ap_tracer" -> new Projectile(List.of(COPPER_JACKET, steel(core), GLOWSTONE), yield);
            case "api_t" -> new Projectile(List.of(COPPER_JACKET, steel(core), BLAZE, GLOWSTONE), yield);
            case "expanding", "subsonic" -> new Projectile(List.of(COPPER_JACKET, lead(core + 1)), yield);   // heavier lead
            case "solid" -> new Projectile(List.of(new Part("forge:plates/copper", size.plates() + 1)), yield);       // monolithic copper
            // 12 gauge: a solid lead slug; steel darts; magnesium (aluminium dust stands in) and incendiary pellets
            case "slug" -> new Projectile(List.of(lead(4)), yield);
            case "flechette" -> new Projectile(List.of(steel(2)), yield);
            case "dragons_breath" -> new Projectile(List.of(new Part("forge:dusts/aluminum", 2), BLAZE), yield);
            // 40mm: the plain warhead's steel body and fuze, filled with an incendiary or smoke (sulfur) charge
            case "grenade_incendiary" -> new Projectile(List.of(new Part("forge:plates/steel", 1),
                    new Part("item:immersiveengineering:component_iron", 1), BLAZE, new Part("forge:gunpowder", 1)), yield);
            case "grenade_smoke" -> new Projectile(List.of(new Part("forge:plates/aluminum", 1),
                    new Part("item:immersiveengineering:component_iron", 1), new Part("forge:dusts/sulfur", 2)), yield);
            default -> throw new IllegalArgumentException("unknown Zero Contact projectile kind " + kind);
        };
    }

    static int zeroContact() throws IOException {
        Path tsv = Path.of("src/main/resources/assets/" + MOD + "/zerocontact_variants.tsv");
        Map<String, String> blueprintOf = new LinkedHashMap<>();
        ZC_BLUEPRINTS.forEach((bp, cals) -> cals.forEach(c -> blueprintOf.put(c, bp)));
        Map<String, Integer> perBlueprint = new LinkedHashMap<>();
        int n = 0;
        for (String line : Files.readAllLines(tsv, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            String variant = f[0], caliber = f[1], kind = f[3];
            String bp = blueprintOf.get(caliber);
            if (bp == null) throw new IllegalStateException("no Zero Contact blueprint for " + caliber);
            perBlueprint.merge(bp, 1, Integer::sum);
            Projectile p = zcProjectile(caliber, kind);
            List<String> inputs = new ArrayList<>();
            for (Part part : p.inputs()) inputs.add(part.json());
            write("blueprint/zerocontact/projectile_" + variant, """
                    {
                    %s  "type": "immersiveengineering:blueprint",
                      "category": "%s",
                      "inputs": [
                        %s
                      ],
                      "result": {"item": "%s:projectile_%s", "count": %d}
                    }
                    """.formatted(ZC_CONDITION, ZC + "_" + bp, String.join(",\n    ", inputs), MOD, variant, p.count()));
            write("ammo_assembly/zerocontact/" + variant, """
                    {
                    %s  "type": "immersive_munitions:ammo_assembly",
                      "casing": {"item": "%s:empty_casing_%s"},
                      "projectile": {"item": "%s:projectile_%s"},
                      "gunpowder": {"tag": "forge:gunpowder"},
                      "result": {"ammo": "item:%s:%s", "count": 1}
                    }
                    """.formatted(ZC_CONDITION, MOD, caliber, MOD, variant, ZC, variant));
            n += 2;
        }
        for (Map.Entry<String, Integer> e : perBlueprint.entrySet()) {
            if (e.getValue() > MAX_PER_BLUEPRINT)
                throw new IllegalStateException(e.getKey() + " has " + e.getValue() + " variants; IE's workbench fits " + MAX_PER_BLUEPRINT);
            n += blueprintRecipe(ZC + "_" + e.getKey(), ZC_TOP_ROWS.get(e.getKey()), "{\"tag\": \"forge:plates/lead\"}", ZC_CONDITION);
        }
        return n;
    }

    /*
     * The Immersive Armorer gun pack's ammo that isn't a cartridge, made in IE's machines (all automatable: the
     * Metal Press, the Bottling Machine, and blueprints, which IE's Automated Engineer's Workbench crafts too).
     * RemovedRecipes switches the pack's own gun smith recipes off, and without the pack drops these too.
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
    static String ammo(String id, int count) {
        return "{\"item\": \"tacz:ammo\", \"nbt\": \"{AmmoId:\\\"%s:%s\\\"}\", \"count\": %d}".formatted(ARMORER, id, count);
    }
    record Cell(String id, List<Part> inputs, int count) {}
    static final Part CAN = new Part("forge:plates/aluminum", 1);
    static final List<Cell> CELLS = List.of(
            new Cell("burst_capacitor", List.of(CAN, new Part("forge:wires/copper", 2), new Part("forge:dusts/redstone", 2)), 4),
            new Cell("stream_capacitor", List.of(CAN, new Part("forge:wires/electrum", 2),
                    new Part("item:immersiveengineering:component_electronic", 1), new Part("forge:dusts/redstone", 2)), 4),
            new Cell("high_power_capacitor", List.of(CAN, new Part("forge:wires/steel", 2),
                    new Part("item:immersiveengineering:electron_tube", 1), new Part("forge:dusts/redstone", 3)), 2));
    record Fuel(String tag, int perCanister, String mod) {}
    static final List<Fuel> CHEMICAL_FUELS = List.of(
            new Fuel("napalm", 50, "immersivepetroleum"), new Fuel("gasoline", 100, "immersivepetroleum"),
            new Fuel("diesel", 125, "immersivepetroleum"), new Fuel("biodiesel", 125, null),
            new Fuel("ethanol", 200, null), new Fuel("creosote", 250, null));

    static int armorerAmmo() throws IOException {
        int n = 0;
        write("metal_press/cut_steel_rod", """
                {
                  "type": "immersiveengineering:metal_press",
                  "input": {"tag": "forge:rods/steel"},
                  "mold": "immersiveengineering:mold_rod",
                  "result": %s,
                  "energy": %d
                }
                """.formatted(ammo("cut_steel_rod", 4), PRESS_ENERGY));
        n++;
        for (Cell cell : CELLS) {
            List<String> inputs = new ArrayList<>();
            for (Part part : cell.inputs()) inputs.add(part.json());
            write("blueprint/" + cell.id(), """
                    {
                      "type": "immersiveengineering:blueprint",
                      "category": "%s",
                      "inputs": [
                        %s
                      ],
                      "result": %s
                    }
                    """.formatted(CELLS_BLUEPRINT, String.join(",\n    ", inputs), ammo(cell.id(), cell.count())));
            n++;
        }
        // the empty fuel canister: an aluminium body and a steel cap, 4 at a time
        write("blueprint/empty_fuel_canister", """
                {
                  "type": "immersiveengineering:blueprint",
                  "category": "%s",
                  "inputs": [
                    %s,
                    %s
                  ],
                  "result": {"item": "%s:empty_fuel_canister", "count": 4}
                }
                """.formatted(CELLS_BLUEPRINT, new Part("forge:plates/aluminum", 2).json(), new Part("forge:plates/steel", 1).json(), MOD));
        n++;
        n += blueprintRecipe(CELLS_BLUEPRINT, " B ", "{\"item\": \"immersiveengineering:electron_tube\"}");
        for (Fuel fuel : CHEMICAL_FUELS) {
            String conditions = fuel.mod() == null ? "" : """
                      "conditions": [{"type": "forge:mod_loaded", "modid": "%s"}],
                    """.formatted(fuel.mod());
            write("bottling/chemical_from_" + fuel.tag(), """
                    {
                    %s  "type": "immersiveengineering:bottling_machine",
                      "input": {"item": "%s:empty_fuel_canister"},
                      "fluid": {"tag": "forge:%s", "amount": %d},
                      "results": [%s]
                    }
                    """.formatted(conditions, MOD, fuel.tag(), fuel.perCanister(), ammo("chemical", 1)));
            n++;
        }
        return n;
    }

    /*
     * TaCZ's RPG-7 round, built like a cartridge: the booster tube (a paper tube with a steel base, nozzle and folded
     * fins) is the casing and the rocket (a steel body and motor, a copper shaped-charge liner, a mechanical impact
     * fuze and its sustainer charge) the projectile, both on the heavy projectiles blueprint; the Ammunition
     * Assembler fills the booster with gunpowder and seats the rocket (recipes/ammo_assembly/rpg_rocket.json).
     */
    static int rpgParts() throws IOException {
        write("blueprint/empty_casing_rpg_rocket", """
                {
                  "type": "immersiveengineering:blueprint",
                  "category": "%s",
                  "inputs": [
                    %s,
                    %s
                  ],
                  "result": {"item": "%s:empty_casing_rpg_rocket", "count": 2}
                }
                """.formatted(HEAVY, new Part("item:minecraft:paper", 3).json(), new Part("forge:plates/steel", 1).json(), MOD));
        write("blueprint/projectile_rpg_rocket", """
                {
                  "type": "immersiveengineering:blueprint",
                  "category": "%s",
                  "inputs": [
                    %s,
                    %s,
                    %s,
                    %s
                  ],
                  "result": {"item": "%s:projectile_rpg_rocket"}
                }
                """.formatted(HEAVY, new Part("forge:plates/steel", 2).json(), new Part("forge:plates/copper", 1).json(),
                new Part("item:immersiveengineering:component_iron", 1).json(), new Part("forge:gunpowder", 1).json(), MOD));
        return RPG_PARTS;
    }

    /*
     * Hand-loading, for before the Ammunition Assembler: every assembler recipe (recipe/ammo_assembly, the hand-written
     * ones and Zero Contact's above) as a shapeless crafting recipe with the same cost, its casing, projectile and
     * gunpowder making one round. Written to crafting/handload/, mirroring the assembler's folders, with the same load
     * conditions. Crafting recipes work in IE's Engineer's Crafting Table and the vanilla one alike.
     */
    static int handloading() throws IOException {
        Path from = RECIPES.resolve("ammo_assembly");
        java.util.regex.Pattern field = java.util.regex.Pattern.compile("\"(casing|projectile|gunpowder|ammo|count)\":\\s*(\\{[^}]*\\}|\"[^\"]*\"|\\d+)");
        java.util.regex.Pattern conditions = java.util.regex.Pattern.compile("\\s*\"conditions\":\\s*\\[.*?\\],\\n", java.util.regex.Pattern.DOTALL);
        List<Path> files;
        try (var walk = Files.walk(from)) { files = walk.filter(p -> p.toString().endsWith(".json")).sorted().toList(); }
        int n = 0;
        for (Path file : files) {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, String> f = new LinkedHashMap<>();
            for (var m = field.matcher(json); m.find(); ) f.put(m.group(1), m.group(2));
            for (String key : List.of("casing", "projectile", "gunpowder", "ammo"))
                if (!f.containsKey(key)) throw new IllegalStateException(file + " has no " + key);
            int count = Integer.parseInt(f.getOrDefault("count", "1"));
            if (f.get("gunpowder").contains("\"count\"")) throw new IllegalStateException(file + ": more than one gunpowder; add it to the crafting recipe");
            String ammo = f.get("ammo").replace("\"", "");
            String result = ammo.startsWith("item:")
                    ? "{\"item\": \"%s\", \"count\": %d}".formatted(ammo.substring(5), count)
                    : "{\"item\": \"tacz:ammo\", \"count\": %d, \"nbt\": \"{AmmoId:\\\"%s\\\"}\"}"
                            .formatted(count, ammo.contains(":") ? ammo : "tacz:" + ammo);
            var cond = conditions.matcher(json);
            String condition = cond.find() ? "  " + cond.group().strip() + "\n" : "";
            String name = from.relativize(file).toString().replace('\\', '/').replaceFirst("\\.json$", "");
            write("crafting/handload/" + name, """
                    {
                    %s  "type": "minecraft:crafting_shapeless",
                      "category": "equipment",
                      "ingredients": [
                        %s,
                        %s,
                        %s
                      ],
                      "result": %s
                    }
                    """.formatted(condition, f.get("casing"), f.get("projectile"), f.get("gunpowder"), result));
            n++;
        }
        return n;
    }

    static int blueprintRecipe(String category, String topRow, String topIngredient) throws IOException {
        return blueprintRecipe(category, topRow, topIngredient, "");
    }

    static int blueprintRecipe(String category, String topRow, String topIngredient, String conditions) throws IOException {
        write("crafting/blueprint_" + category, """
                {
                %s  "type": "minecraft:crafting_shaped",
                  "category": "misc",
                  "key": {
                    "B": %s,
                    "d": {"tag": "forge:dyes/blue"},
                    "p": {"item": "minecraft:paper"}
                  },
                  "pattern": ["%s", "ddd", "ppp"],
                  "result": {"item": "immersiveengineering:blueprint", "nbt": {"blueprint": "%s"}},
                  "show_notification": true
                }
                """.formatted(conditions, topIngredient, topRow, category));
        return 1;
    }

    static void write(String name, String json) throws IOException {
        Path file = RECIPES.resolve(name + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, json, StandardCharsets.UTF_8);
    }
}
