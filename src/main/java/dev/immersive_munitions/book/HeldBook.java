package dev.immersive_munitions.book;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The blueprints of the Blueprint Binder in a player's hand, read from and written to the stack's NBT. Valid while that
 * same stack is still in the hand. While it's open, the book shows open in the reader's hand ("Reading" tag, cleared
 * again by BlueprintBookItem if the screen closed some other way).
 */
public class HeldBook implements BlueprintStorage {
    public static final String READING = "Reading";

    private final ItemStack book;
    private final Player player;

    public HeldBook(ItemStack book, Player player) {
        this.book = book;
        this.player = player;
    }

    @Override
    public BookContents contents() {
        return BookContents.of(book);
    }

    @Override
    public void setContents(BookContents contents) {
        BookContents.set(book, contents);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && (player.getMainHandItem() == book || player.getOffhandItem() == book);
    }

    // everyone around sees it open in the reader's hand, with a page turn
    @Override
    public void startOpen(Player player) {
        if (player.level().isClientSide) return;
        book.getOrCreateTag().putBoolean(READING, true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void stopOpen(Player player) {
        if (player.level().isClientSide) return;
        book.removeTagKey(READING);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    public static boolean isReading(ItemStack book) {
        return book.hasTag() && book.getTag().getBoolean(READING);
    }
}
