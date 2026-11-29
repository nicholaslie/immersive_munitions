package dev.immersive_munitions;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Common config: whether zinc ore generates and whether it steps aside for Immersive Geology or Create, and which
 * other mods' recipes are switched off (TaCZ's ammo, IE's guns, Zero Contact's ammo).
 */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ZINC_WORLDGEN;
    public static final ForgeConfigSpec.BooleanValue YIELD_TO_GEOLOGY;
    public static final ForgeConfigSpec.BooleanValue YIELD_TO_CREATE;
    public static final ForgeConfigSpec.BooleanValue REMOVE_TACZ_AMMO;
    public static final ForgeConfigSpec.BooleanValue REMOVE_IE_WEAPONS;
    public static final ForgeConfigSpec.BooleanValue REMOVE_ZERO_CONTACT_AMMO;
    public static final ForgeConfigSpec.BooleanValue ARMORER_USE_ZERO_CONTACT_AMMO;
    public static final ForgeConfigSpec.BooleanValue ARMORER_ZERO_CONTACT_STATS;
    public static final ForgeConfigSpec.BooleanValue ZERO_CONTACT_DEFAULT_STATS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("zinc_worldgen");
        ZINC_WORLDGEN = builder
                .comment("Generate zinc ore.")
                .define("enabled", true);
        YIELD_TO_GEOLOGY = builder
                .comment("Skip zinc ore when Immersive Geology is installed, since it has its own zinc ores",
                        "(sphalerite, smithsonite). Set to false to generate both.")
                .define("disable_when_immersive_geology_present", true);
        YIELD_TO_CREATE = builder
                .comment("Skip zinc ore when Create is installed, since it has its own zinc ore. Set to false to generate both.")
                .define("disable_when_create_present", true);
        builder.pop();

        builder.comment("Recipes this mod switches off, so ammunition comes from the Ammunition Assembler.",
                "Changes apply on the next world load or /reload.").push("recipes");
        REMOVE_TACZ_AMMO = builder
                .comment("Remove the gun smith table's ammo recipes (TaCZ's default gun pack and any other gun pack).")
                .define("remove_tacz_ammo_recipes", true);
        REMOVE_IE_WEAPONS = builder
                .comment("Remove Immersive Engineering's revolver, railgun, chemthrower and both turrets, with their bullets,",
                        "casings, revolver parts, both bullet blueprints, the casing mold, and the upgrades only they use.",
                        "They're also hidden from JEI and IE's creative tab and left out of chest loot and villager trades.",
                        "Items already in a world keep working.")
                .define("remove_ie_weapons", true);
        REMOVE_ZERO_CONTACT_AMMO = builder
                .comment("Remove Zero Contact's Workbench recipes for its ammo variants (AP, tracer, hollow point and the rest),",
                        "which the Ammunition Assembler makes from their own projectiles. Its armour and gear recipes stay.",
                        "Zero Contact loads that list at startup, so this one needs a game restart.")
                .define("remove_zerocontact_ammo_recipes", true);
        builder.pop();

        builder.comment("Zero Contact. Only acts when it's installed.").push("zerocontact");
        ZERO_CONTACT_DEFAULT_STATS = builder
                .comment("Give TaCZ's calibers that Zero Contact has no stats for (5.45x39, .300 BLK, 7.92x57, 40mm) stats of their",
                        "own, so its armour stops and takes damage from their default rounds like any other.",
                        "Needs a game restart to turn off.")
                .define("default_round_stats", true);
        builder.pop();

        builder.comment("The Immersive Armorer gun pack with Zero Contact. Only acts when both are installed.",
                "Changes apply on the next world load or /reload.").push("armorer_zerocontact");
        ARMORER_USE_ZERO_CONTACT_AMMO = builder
                .comment("Immersive Armorer guns whose ammo has a standard equivalent fire that instead, so Zero Contact's",
                        "variants fit them: the assault rifle takes 7.62x51 (.308) in place of AP Ammo, the Brake revolver",
                        ".357 Magnum and the Legend pistol .45 ACP in place of .454 Casull. The pack's own AP Ammo and .454 Casull",
                        "and our parts for them are then hidden.")
                .define("use_zerocontact_ammo", true);
        ARMORER_ZERO_CONTACT_STATS = builder
                .comment("Give the Immersive Armorer's other ammo (20mm, steel rod, capacitor cells, chemical) Zero",
                        "Contact stats, so its armour stops and takes damage from them like from any other round. Needs a game restart",
                        "to turn off.")
                .define("zerocontact_stats", true);
        builder.pop();

        SPEC = builder.build();
    }

    private Config() {}
}
