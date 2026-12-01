package dev.immersive_munitions.book;

import net.minecraft.world.entity.player.Player;

/** Where a Blueprint Binder's blueprints live: a placed book's block entity, or a book in a player's hand (HeldBook). */
public interface BlueprintStorage {
    BookContents contents();

    void setContents(BookContents contents);

    boolean stillValid(Player player);

    default void startOpen(Player player) {}

    default void stopOpen(Player player) {}
}
