package dev.immersive_munitions.book;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * The Blueprint Binder's index: every blueprint type with recipes in this world, each with the group it's shown under
 * (the mod whose recipes make it: a namespace, or "zerocontact" for this mod's Zero Contact blueprints), sorted by
 * group and then in a fixed order, plus any blueprint the book holds whose type has no recipes now, under UNUSED.
 * Worked out on the server and sent with the screen, so both sides lay it out alike.
 */
public record BookIndex(List<String> types, List<String> groups) {
    public static final String IE = "immersiveengineering", MUNITIONS = "immersive_munitions", ZERO_CONTACT = "zerocontact";
    /** Blueprints the book holds whose type has no recipes now (its mod removed or turned off): kept, shown last. */
    public static final String UNUSED = "unused";

    // within a group, these types first in this order; the rest alphabetically
    private static final List<String> ORDER = List.of("components", "molds", "automatons", "bannerpatterns", "warning_sign",
            "bullet", "specialBullet", "pistol_projectiles", "rifle_projectiles", "heavy_projectiles", "energy_cells");

    public static final StreamCodec<RegistryFriendlyByteBuf, BookIndex> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), BookIndex::types,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), BookIndex::groups,
            BookIndex::new);

    /** @param contents the book's blueprints: any whose type has no recipes get a slot under UNUSED, to take them out */
    public static BookIndex of(Level level, BookContents contents) {
        record Entry(String type, String group) {}
        List<Entry> entries = new ArrayList<>();
        Set<String> types = BlueprintCraftingRecipe.getCategoriesWithRecipes(level);
        for (String type : types) entries.add(new Entry(type, group(level, type)));
        for (String type : contents.blueprints().keySet()) if (!types.contains(type)) entries.add(new Entry(type, UNUSED));
        entries.sort(Comparator.<Entry>comparingInt(e -> rank(e.group())).thenComparing(Entry::group)
                .thenComparingInt(e -> ORDER.contains(e.type()) ? ORDER.indexOf(e.type()) : ORDER.size()).thenComparing(Entry::type));
        return new BookIndex(entries.stream().map(Entry::type).toList(), entries.stream().map(Entry::group).toList());
    }

    /** IE first, then this mod, then other addons, then Zero Contact's variants, then the unused. */
    private static int rank(String group) {
        return switch (group) {
            case IE -> 0;
            case MUNITIONS -> 1;
            case ZERO_CONTACT -> 3;
            case UNUSED -> 4;
            default -> 2;
        };
    }

    /** The mod a type belongs to: IE's if IE has recipes for it, else the namespace of its first recipe. */
    private static String group(Level level, String type) {
        if (type.startsWith(ZERO_CONTACT)) return ZERO_CONTACT;
        String first = null;
        for (RecipeHolder<BlueprintCraftingRecipe> recipe : BlueprintCraftingRecipe.findRecipes(level, type)) {
            String ns = recipe.id().getNamespace();
            if (ns.equals(IE)) return IE;
            if (first == null) first = ns;
        }
        return first != null ? first : IE;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        STREAM_CODEC.encode(buf, this);
    }

    public static BookIndex read(RegistryFriendlyByteBuf buf) {
        return STREAM_CODEC.decode(buf);
    }
}
