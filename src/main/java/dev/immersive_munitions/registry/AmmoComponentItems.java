package dev.immersive_munitions.registry;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.compat.ZeroContactCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Casings, projectiles and molds for each caliber. The maps are keyed by caliber, the ammo id's path ("9mm" for
 * tacz:9mm, "454_casul" for immersive_armorer:454_casul); {@link #ammoId} gives the full id.
 */
public final class AmmoComponentItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ImmersiveMunitions.MODID);

    /** TaCZ's default gun pack. */
    public static final List<String> TACZ_CALIBERS = List.of(
            "12g", "22wmr", "300blk", "308", "30_06", "338", "357mag", "40mm", "45_70", "45acp",
            "46x30", "500mag", "50ae", "50bmg", "545x39", "556x45", "57x28", "58x42", "68x51fury",
            "762x25", "762x39", "762x54", "792x57", "9mm");
    /** The Immersive Armorer gun pack's cartridges (its other ammo is made in IE's machines, see ArmorerCompat). */
    public static final List<String> ARMORER_CALIBERS = List.of("454_casul", "ap_ammo", "20mm");
    public static final List<String> CALIBERS = Stream.concat(TACZ_CALIBERS.stream(), ARMORER_CALIBERS.stream()).toList();

    /** The full TaCZ ammo id for a caliber. */
    public static ResourceLocation ammoId(String caliber) {
        return ResourceLocation.fromNamespaceAndPath(
                ARMORER_CALIBERS.contains(caliber) ? "immersive_armorer" : "tacz", caliber);
    }

    /**
     * TaCZ's RPG-7 round, built like a cartridge in the Ammunition Assembler: its booster tube is the casing and the
     * rocket the projectile (both from the Engineer's Workbench, so no mold). It's in EMPTY_CASINGS and PROJECTILES
     * but not CALIBERS, which also drive the molds.
     */
    public static final String RPG = "rpg_rocket";

    public static final Map<String, DeferredHolder<Item, Item>> EMPTY_CASINGS = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<Item, Item>> PROJECTILES = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<Item, Item>> CASING_MOLDS = new LinkedHashMap<>();

    static {
        for (String caliber : CALIBERS) {
            EMPTY_CASINGS.put(caliber, register("empty_casing_" + caliber));
            PROJECTILES.put(caliber, register("projectile_" + caliber));
            CASING_MOLDS.put(caliber, ITEMS.register("mold_casing_" + caliber, () -> new MoldItem(new Item.Properties())));
        }
        EMPTY_CASINGS.put(RPG, register("empty_casing_" + RPG));
        PROJECTILES.put(RPG, register("projectile_" + RPG));
    }

    /**
     * Zero Contact's ammo variants (ZeroContactCompat): a projectile each, keyed by variant ("9x19ap"), which the
     * Ammunition Assembler seats in the plain caliber's casing. Registered with or without Zero Contact (so worlds
     * keep them), and hidden without it.
     */
    public static final Map<String, DeferredHolder<Item, Item>> ZERO_CONTACT_PROJECTILES = new LinkedHashMap<>();

    static {
        for (ZeroContactCompat.Variant v : ZeroContactCompat.VARIANTS)
            ZERO_CONTACT_PROJECTILES.put(v.id(), register("projectile_" + v.id()));
    }

    /** The Immersive Armorer's flammable chemical comes in this, filled in the Bottling Machine (ArmorerCompat). */
    public static final DeferredHolder<Item, Item> EMPTY_FUEL_CANISTER = register("empty_fuel_canister");

    private static DeferredHolder<Item, Item> register(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private AmmoComponentItems() {}
}
