package dev.immersive_munitions.book;

import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * A placed Blueprint Binder: its blueprints (one per blueprint type), whether it's been left open, and who's reading
 * it, counted like a barrel's viewers. Placing the item loads its BlockEntityTag here; breaking it copies the blueprints
 * and name back to the item (the loot table).
 */
public class BlueprintBookBlockEntity extends BlockEntity implements MenuProvider, Nameable, BlueprintStorage {
    private BookContents contents = BookContents.EMPTY;
    @Nullable private Component name;
    // left open on purpose (sneak-right-click); the book also lies open while anyone has its screen open
    private boolean propped;

    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            showOpen(true);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            showOpen(false);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int after) {}

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof BlueprintBookMenu menu && menu.storage() == BlueprintBookBlockEntity.this;
        }
    };

    public BlueprintBookBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlueprintBook.BLOCK_ENTITY.get(), pos, state);
    }

    // ---- storage ----

    @Override
    public BookContents contents() {
        return contents;
    }

    @Override
    public void setContents(BookContents contents) {
        this.contents = contents;
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) openers.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) openers.decrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
    }

    // ---- name and menu ----

    public void setCustomName(@Nullable Component name) {
        this.name = name;
        setChanged();
    }

    @Override
    public Component getName() {
        return name != null ? name : Component.translatable("container.immersive_munitions.blueprint_book");
    }

    @Nullable
    @Override
    public Component getCustomName() {
        return name;
    }

    @Override
    public Component getDisplayName() {
        return getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BlueprintBookMenu(id, inventory, this, BookIndex.of(player.level(), contents()), -1);
    }

    // ---- open and closed ----

    /** Sneak-right-click: leaves the book lying open, or closes it again (no screen). */
    public void toggleOpen() {
        propped = !propped;
        setChanged();
        showOpen(openers.getOpenerCount() > 0);
    }

    // the block shows the book open while it's propped open or being read, with a page turn or the book closing
    private void showOpen(boolean reading) {
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        BlockState state = level.getBlockState(getBlockPos());
        boolean open = propped || reading;
        if (!state.hasProperty(BlueprintBookBlock.OPEN) || state.getValue(BlueprintBookBlock.OPEN) == open) return;
        level.playSound(null, getBlockPos(), open ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0f, 1.0f);
        level.setBlock(getBlockPos(), state.setValue(BlueprintBookBlock.OPEN, open), 3);
    }

    /** Scheduled by the counter: closes the book if its viewers left without closing the screen (logged out, moved away). */
    public void recheckOpen() {
        if (!remove) openers.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
    }

    // ---- saving ----

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        contents = tag.contains(BookContents.TAG) ? BookContents.load(tag.getCompound(BookContents.TAG)) : BookContents.EMPTY;
        name = tag.contains("CustomName") ? Component.Serializer.fromJson(tag.getString("CustomName")) : null;
        propped = tag.getBoolean("Propped");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (contents.count() > 0) tag.put(BookContents.TAG, contents.save());
        if (name != null) tag.putString("CustomName", Component.Serializer.toJson(name));
        if (propped) tag.putBoolean("Propped", true);
    }
}
