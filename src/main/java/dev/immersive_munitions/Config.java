package dev.immersive_munitions;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Common config (config/immersive_munitions-common.toml): worldgen, the recipes this mod switches off or adds, villager
 * trades, and each mod integration. Every option has a description and a translation key
 * (immersive_munitions.configuration.<name>, named in the lang file), so config screens from mods like
 * Configured can show and edit them. Machine speed is per world, in ServerConfig.
 */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    // worldgen
    public static final ForgeConfigSpec.BooleanValue ZINC_WORLDGEN;
    public static final ForgeConfigSpec.BooleanValue YIELD_TO_GEOLOGY;
    public static final ForgeConfigSpec.BooleanValue YIELD_TO_CREATE;
    public static final ForgeConfigSpec.BooleanValue SPHALERITE_VEIN;
    // recipes
    public static final ForgeConfigSpec.BooleanValue REMOVE_TACZ_AMMO;
    public static final ForgeConfigSpec.BooleanValue REMOVE_IE_WEAPONS;
    public static final ForgeConfigSpec.BooleanValue REMOVE_ZERO_CONTACT_AMMO;
    public static final ForgeConfigSpec.BooleanValue HAND_LOADING;
    // villagers
    public static final ForgeConfigSpec.BooleanValue GUNSMITH_TRADES;
    // integrations
    public static final ForgeConfigSpec.BooleanValue ARMORER_ENABLED;
    public static final ForgeConfigSpec.BooleanValue ZERO_CONTACT_ENABLED;
    public static final ForgeConfigSpec.BooleanValue ZERO_CONTACT_DEFAULT_STATS;
    public static final ForgeConfigSpec.BooleanValue ARMORER_USE_ZERO_CONTACT_AMMO;
    public static final ForgeConfigSpec.BooleanValue ARMORER_ZERO_CONTACT_STATS;
    public static final ForgeConfigSpec.BooleanValue PETROLEUM_FUELS;

    static final String KEY = ImmersiveMunitions.MODID + ".configuration.";

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Zinc ore and the Excavator's Sphalerite vein.").translation(KEY + "zinc_worldgen").push("zinc_worldgen");
        ZINC_WORLDGEN = builder
                .comment("Generate zinc ore in the Overworld.")
                .translation(KEY + "enabled").worldRestart()
                .define("enabled", true);
        YIELD_TO_GEOLOGY = builder
                .comment("Skip our zinc ore when Immersive Geology is installed, since it has its own zinc ores",
                        "(sphalerite, smithsonite). Set to false to generate both.")
                .translation(KEY + "disable_when_immersive_geology_present").worldRestart()
                .define("disable_when_immersive_geology_present", true);
        YIELD_TO_CREATE = builder
                .comment("Skip our zinc ore when Create is installed, since it has its own zinc ore. Set to false to generate both.")
                .translation(KEY + "disable_when_create_present").worldRestart()
                .define("disable_when_create_present", true);
        SPHALERITE_VEIN = builder
                .comment("Add the Sphalerite mineral vein (mostly zinc, with lead, sulfur and silver) to IE's Excavator.",
                        "It's always left out when Immersive Geology is installed, which has zinc veins of its own.")
                .translation(KEY + "sphalerite_vein").worldRestart()
                .define("sphalerite_vein", true);
        builder.pop();

        builder.comment("Recipes this mod switches off or adds. Changes apply on the next world load or /reload.")
                .translation(KEY + "recipes").push("recipes");
        REMOVE_TACZ_AMMO = builder
                .comment("Remove the gun smith table's ammo recipes (TaCZ's default gun pack and any other gun pack),",
                        "so ammunition comes from IE.")
                .translation(KEY + "remove_tacz_ammo_recipes").worldRestart()
                .define("remove_tacz_ammo_recipes", true);
        REMOVE_IE_WEAPONS = builder
                .comment("Remove Immersive Engineering's revolver, railgun, chemthrower and both turrets, with their bullets,",
                        "casings, revolver parts, both bullet blueprints, the casing mold, and the upgrades only they use.",
                        "They're also hidden from JEI and IE's creative tab and left out of chest loot and villager trades.",
                        "Items already in a world keep working.")
                .translation(KEY + "remove_ie_weapons").worldRestart()
                .define("remove_ie_weapons", true);
        HAND_LOADING = builder
                .comment("Let every round be crafted by hand from its casing, projectile and gunpowder, at the same cost as",
                        "the Ammunition Assembler. Set to false to make the assembler the only way to make ammo.")
                .translation(KEY + "hand_loading").worldRestart()
                .define("hand_loading", true);
        REMOVE_ZERO_CONTACT_AMMO = builder
                .comment("With Zero Contact: remove its Workbench recipes for its ammo variants (AP, tracer, hollow point and",
                        "the rest), which the Ammunition Assembler makes from their own projectiles. Its armour and gear",
                        "recipes stay. Zero Contact loads that list at startup, so this needs a game restart.")
                .translation(KEY + "remove_zerocontact_ammo_recipes").worldRestart()
                .define("remove_zerocontact_ammo_recipes", true);
        builder.pop();

        builder.comment("Villager trades.").translation(KEY + "villagers").push("villagers");
        GUNSMITH_TRADES = builder
                .comment("IE's Gunsmith sells this mod's projectile blueprints (and, with Zero Contact, its variant",
                        "blueprints at Master level) and buys brass, gunpowder and lead. Applies to villagers that gain",
                        "trades after the change.")
                .translation(KEY + "gunsmith_trades").worldRestart()
                .define("gunsmith_trades", true);
        builder.pop();

        builder.comment("The Immersive Armorer gun pack. Only acts when it's installed.")
                .translation(KEY + "immersive_armorer").push("immersive_armorer");
        ARMORER_ENABLED = builder
                .comment("Make the Immersive Armorer's ammo in IE: casings, molds and projectiles for its .454 Casull, AP Ammo",
                        "and 20mm, steel rods from the Metal Press, the capacitor cells, and the flammable chemical. Set to",
                        "false to hide all of it and leave the pack's ammo to its own recipes.")
                .translation(KEY + "armorer_enabled").worldRestart()
                .define("enabled", true);
        builder.pop();

        builder.comment("Zero Contact. Only acts when it's installed.").translation(KEY + "zerocontact").push("zerocontact");
        ZERO_CONTACT_ENABLED = builder
                .comment("Make Zero Contact's 55 ammo variants in IE: a projectile and recipe for each, the six variant",
                        "blueprints, and the Ammunition Assembler recipes. Set to false to hide all of it and leave Zero",
                        "Contact as it is (its Workbench keeps its ammo recipes too).")
                .translation(KEY + "zerocontact_enabled").worldRestart()
                .define("enabled", true);
        ZERO_CONTACT_DEFAULT_STATS = builder
                .comment("Give TaCZ's calibers that Zero Contact has no stats for (5.45x39, .300 BLK, 7.92x57, 40mm) stats of",
                        "their own, so its armour stops and takes damage from their default rounds like any other.")
                .translation(KEY + "default_round_stats").worldRestart()
                .define("default_round_stats", true);
        builder.pop();

        builder.comment("The Immersive Armorer gun pack with Zero Contact. Only acts when both are installed.")
                .translation(KEY + "armorer_zerocontact").push("armorer_zerocontact");
        ARMORER_USE_ZERO_CONTACT_AMMO = builder
                .comment("Immersive Armorer guns whose ammo has a standard equivalent fire that instead, so Zero Contact's",
                        "variants fit them: the assault rifle takes 7.62x51 (.308) in place of AP Ammo, the Brake revolver",
                        ".357 Magnum and the Legend pistol .45 ACP in place of .454 Casull. The pack's own AP Ammo and",
                        ".454 Casull and our parts for them are then hidden.")
                .translation(KEY + "use_zerocontact_ammo").worldRestart()
                .define("use_zerocontact_ammo", true);
        ARMORER_ZERO_CONTACT_STATS = builder
                .comment("Give the Immersive Armorer's other ammo (20mm, steel rod, capacitor cells, chemical) Zero Contact",
                        "stats, so its armour stops and takes damage from them like from any other round.")
                .translation(KEY + "zerocontact_stats").worldRestart()
                .define("zerocontact_stats", true);
        builder.pop();

        builder.comment("Immersive Petroleum. Only acts when it and the Immersive Armorer are installed.")
                .translation(KEY + "immersive_petroleum").push("immersive_petroleum");
        PETROLEUM_FUELS = builder
                .comment("Let the Bottling Machine fill the flammable chemical canister with Immersive Petroleum's diesel,",
                        "gasoline and napalm, as well as IE's creosote, ethanol and biodiesel.")
                .translation(KEY + "chemical_fuels").worldRestart()
                .define("chemical_fuels", true);
        builder.pop();

        SPEC = builder.build();
    }

    private Config() {}
}
