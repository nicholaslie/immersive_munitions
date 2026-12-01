package dev.immersive_munitions.book;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What a Blueprint Binder holds: one blueprint per blueprint type ("molds", "rifle_projectiles", ...), keyed by type, so
 * adding or removing a mod never moves a blueprint into another type's slot. Immutable (a data component); change it
 * with with().
 */
public record BookContents(Map<String, ItemStack> blueprints) {
    public static final BookContents EMPTY = new BookContents(Map.of());

    public static final Codec<BookContents> CODEC = Codec.unboundedMap(Codec.STRING, ItemStack.CODEC)
            .xmap(BookContents::new, BookContents::blueprints);
    public static final StreamCodec<RegistryFriendlyByteBuf, BookContents> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, String, ItemStack, Map<String, ItemStack>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ItemStack.STREAM_CODEC)
                    .map(BookContents::new, BookContents::blueprints);

    public BookContents {
        Map<String, ItemStack> copy = new LinkedHashMap<>();
        blueprints.forEach((type, stack) -> { if (!stack.isEmpty()) copy.put(type, stack.copy()); });
        blueprints = java.util.Collections.unmodifiableMap(copy);
    }

    /**
     * A copy of the blueprint held for a type. Never the stored stack itself: a data component must not change, and
     * Minecraft shrinks and splits the stacks it takes from slots (a blueprint taken out and put down elsewhere would
     * empty the one still recorded here and in every copy of this component, which then can't be saved).
     */
    public ItemStack get(String type) {
        ItemStack stack = blueprints.get(type);
        return stack == null ? ItemStack.EMPTY : stack.copy();
    }

    public BookContents with(String type, ItemStack stack) {
        Map<String, ItemStack> next = new LinkedHashMap<>(blueprints);
        if (stack.isEmpty()) next.remove(type);
        else next.put(type, stack);
        return new BookContents(next);
    }

    public int count() {
        return blueprints.size();
    }

    // data components are compared by value
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof BookContents other) || other.blueprints.size() != blueprints.size()) return false;
        for (Map.Entry<String, ItemStack> e : blueprints.entrySet())
            if (!ItemStack.matches(e.getValue(), other.get(e.getKey()))) return false;
        return true;
    }

    @Override
    public int hashCode() {
        int h = 0;
        for (Map.Entry<String, ItemStack> e : blueprints.entrySet()) h += Objects.hash(e.getKey(), e.getValue().getItem(), e.getValue().getCount());
        return h;
    }
}
