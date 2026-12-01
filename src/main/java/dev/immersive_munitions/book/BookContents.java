package dev.immersive_munitions.book;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What a Blueprint Binder holds: one blueprint per blueprint type ("molds", "rifle_projectiles", ...), keyed by type, so
 * adding or removing a mod never moves a blueprint into another type's slot. Immutable; change it with with().
 * <p>
 * On an item it lives in the stack's BlockEntityTag ("Blueprints"), so placing the book hands it to the block entity,
 * and the loot table copies it back when the book is broken.
 */
public record BookContents(Map<String, ItemStack> blueprints) {
    public static final BookContents EMPTY = new BookContents(Map.of());
    public static final String TAG = "Blueprints";

    public BookContents {
        Map<String, ItemStack> copy = new LinkedHashMap<>();
        blueprints.forEach((type, stack) -> { if (!stack.isEmpty()) copy.put(type, stack.copy()); });
        blueprints = Collections.unmodifiableMap(copy);
    }

    /**
     * A copy of the blueprint held for a type. Never the stored stack itself: Minecraft shrinks and splits the stacks
     * it takes from slots, and a blueprint taken out and put down elsewhere would empty the one still recorded here.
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

    // ---- NBT ----

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        blueprints.forEach((type, stack) -> tag.put(type, stack.save(new CompoundTag())));
        return tag;
    }

    public static BookContents load(CompoundTag tag) {
        Map<String, ItemStack> map = new LinkedHashMap<>();
        for (String type : tag.getAllKeys()) map.put(type, ItemStack.of(tag.getCompound(type)));
        return new BookContents(map);
    }

    /** A book item's blueprints. */
    public static BookContents of(ItemStack book) {
        CompoundTag entity = book.getTagElement("BlockEntityTag");
        return entity != null && entity.contains(TAG) ? load(entity.getCompound(TAG)) : EMPTY;
    }

    /** Writes a book item's blueprints (removing the tag when there are none). */
    public static void set(ItemStack book, BookContents contents) {
        if (contents.count() > 0) {
            book.getOrCreateTagElement("BlockEntityTag").put(TAG, contents.save());
            return;
        }
        CompoundTag entity = book.getTagElement("BlockEntityTag");
        if (entity == null) return;
        entity.remove(TAG);
        if (entity.isEmpty()) book.removeTagKey("BlockEntityTag");
    }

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
