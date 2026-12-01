package dev.immersive_munitions.book;

import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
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
 * it, counted like a barrel's viewers. The contents and name move to and from the item as components when the book is
 * placed and broken (the loot table copies them).
 */
public class BlueprintBookBlockEntity extends BlockEntity implements MenuProvider, BlueprintStorage {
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

    // ---- menu ----

    @Override
    public Component getDisplayName() {
        return name != null ? name : Component.translatable("container.immersive_munitions.blueprint_book");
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

    // ---- saving, and moving to and from the item ----

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = tag.contains("Blueprints")
                ? BookContents.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.get("Blueprints")).result().orElse(BookContents.EMPTY)
                : BookContents.EMPTY;
        name = tag.contains("CustomName") ? Component.Serializer.fromJson(tag.getString("CustomName"), registries) : null;
        propped = tag.getBoolean("Propped");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (contents.count() > 0)
            BookContents.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), contents).result().ifPresent(t -> tag.put("Blueprints", t));
        if (name != null) tag.putString("CustomName", Component.Serializer.toJson(name, registries));
        if (propped) tag.putBoolean("Propped", true);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        contents = input.getOrDefault(ModBlueprintBook.CONTENTS.get(), BookContents.EMPTY);
        name = input.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (contents.count() > 0) builder.set(ModBlueprintBook.CONTENTS.get(), contents);
        if (name != null) builder.set(DataComponents.CUSTOM_NAME, name);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Blueprints");
        tag.remove("CustomName");
    }
}
