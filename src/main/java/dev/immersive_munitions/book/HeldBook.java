package dev.immersive_munitions.book;

import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The blueprints of the Blueprint Binder in a player's hand, read from and written to the stack's contents component.
 * Valid while that same stack is still in the hand. While it's open, the book shows open in the reader's hand.
 */
public class HeldBook implements BlueprintStorage {
    private final ItemStack book;
    private final Player player;

    public HeldBook(ItemStack book, Player player) {
        this.book = book;
        this.player = player;
    }

    @Override
    public BookContents contents() {
        return book.getOrDefault(ModBlueprintBook.CONTENTS.get(), BookContents.EMPTY);
    }

    @Override
    public void setContents(BookContents contents) {
        book.set(ModBlueprintBook.CONTENTS.get(), contents);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && (player.getMainHandItem() == book || player.getOffhandItem() == book);
    }

    // everyone around sees it open in the reader's hand, with a page turn
    @Override
    public void startOpen(Player player) {
        if (player.level().isClientSide) return;
        book.set(ModBlueprintBook.READING.get(), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void stopOpen(Player player) {
        if (player.level().isClientSide) return;
        book.remove(ModBlueprintBook.READING.get());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
