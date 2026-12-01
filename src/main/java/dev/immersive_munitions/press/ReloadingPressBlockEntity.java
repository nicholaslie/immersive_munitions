package dev.immersive_munitions.press;

import dev.immersive_munitions.crafting.AmmoAssemblyRecipe;
import dev.immersive_munitions.registry.ModReloadingPress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;

/**
 * The Turret Press: casings, projectiles and gunpowder in, finished rounds out, one turret step per pull of its
 * lever. Like a real auto-indexing turret press, a round takes four pulls: size and prime, drop the powder, seat the
 * bullet, crimp. Each pull takes PULL_TICKS whoever (or whatever redstone) pulls it, and a round costs what it costs in
 * the Ammunition Assembler (its recipes decide what a casing and projectile make). It's filled and emptied by hand,
 * through its screen: redstone can work the lever, but someone has to come back to restock it and take the rounds.
 */
public class ReloadingPressBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CASING = 0, PROJECTILE = 1, GUNPOWDER = 2, OUTPUT = 3, SLOTS = 4;
    public static final int STEPS = 4, PULL_TICKS = 16;   // a pull: 8 ticks down, a 2-tick dwell, 5 back, a tick at rest

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case CASING -> PressRecipes.isCasing(level, stack);
                case PROJECTILE -> PressRecipes.isProjectile(level, stack);
                case GUNPOWDER -> PressRecipes.isGunpowder(level, stack);
                default -> false;   // rounds only come out
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };

    // turns of the turret since placed: the step a round is at is turns % STEPS; the renderer animates from it
    private int turns;
    private long pullStart = Long.MIN_VALUE / 2;

    public ReloadingPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModReloadingPress.BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler items() {
        return items;
    }

    public int step() {
        return turns % STEPS;
    }

    public int turns() {
        return turns;
    }

    public long pullStart() {
        return pullStart;
    }

    // ---- pulling the lever ----

    /**
     * One pull: the turret's next step, or nothing if the press is mid-pull or can't go on. A round's first pull takes
     * its casing, projectile and gunpowder out of the slots and into the press, so once begun it can be finished whatever
     * is taken out of the slots; the last pull needs room in the output slot.
     */
    public boolean pull() {
        Level level = getLevel();
        if (level == null || level.isClientSide) return false;
        long now = level.getGameTime();
        if (now < pullStart + PULL_TICKS) return false;
        int station = step();   // the die over the ram this pull: 0 size, 1 powder, 2 seat, 3 crimp
        boolean ok = !workRound.isEmpty() || load();   // (a press saved mid-round before this took its parts in then)
        if (ok && station == STEPS - 1 && !fits(workRound)) ok = false;
        if (!ok) {
            level.playSound(null, worldPosition, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 0.5f, 1.4f);
            return false;
        }
        pullStart = now;
        turns++;
        switch (station) {        // each stage sounds like its work
            case 0 -> level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.35f, 1.6f);
            case 1 -> level.playSound(null, worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5f, 1.5f);
            case 2 -> level.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.12f, 1.8f);
            default -> level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4f, 1.7f);
        }
        if (step() == 0) finishRound();   // the fourth pull: crimped, the round comes off
        changed();
        return true;
    }

    // the round being made: its parts, taken in on its first pull, and what it makes
    private ItemStack workCasing = ItemStack.EMPTY, workProjectile = ItemStack.EMPTY, workGunpowder = ItemStack.EMPTY;
    private ItemStack workRound = ItemStack.EMPTY;
    // the round just finished, for the renderer to show through the crimp
    private ItemStack lastRound = ItemStack.EMPTY;

    public ItemStack workCasing() {
        return workCasing;
    }

    public ItemStack workProjectile() {
        return workProjectile;
    }

    public ItemStack workRound() {
        return workRound;
    }

    public ItemStack lastRound() {
        return lastRound;
    }

    /** The parts of an unfinished round, given back when the press is broken. */
    public java.util.List<ItemStack> workParts() {
        return java.util.List.of(workCasing, workProjectile, workGunpowder);
    }

    // takes the next round's parts in, if the slots hold a whole round
    private boolean load() {
        RecipeHolder<AmmoAssemblyRecipe> holder = roundRecipe();
        if (holder == null) return false;
        AmmoAssemblyRecipe recipe = holder.value();
        workCasing = items.extractItem(CASING, recipe.casing.getCount(), false);
        workProjectile = items.extractItem(PROJECTILE, recipe.projectile.getCount(), false);
        workGunpowder = items.extractItem(GUNPOWDER, recipe.gunpowder.getCount(), false);
        workRound = AmmoAssemblyRecipe.output(recipe.ammoId, recipe.count);
        lastRound = ItemStack.EMPTY;
        return true;
    }

    // room for this in the output slot (which takes nothing from outside, so it's checked directly)
    private boolean fits(ItemStack round) {
        ItemStack out = items.getStackInSlot(OUTPUT);
        return out.isEmpty() || (ItemStack.isSameItemSameComponents(out, round) && out.getCount() + round.getCount() <= out.getMaxStackSize());
    }

    /** The recipe for what's loaded, if a round can be made and its output fits; null otherwise. */
    @Nullable
    public RecipeHolder<AmmoAssemblyRecipe> roundRecipe() {
        if (level == null) return null;
        ItemStack casing = items.getStackInSlot(CASING), projectile = items.getStackInSlot(PROJECTILE);
        RecipeHolder<AmmoAssemblyRecipe> holder = AmmoAssemblyRecipe.findForCasing(level, casing, projectile);
        if (holder == null) return null;
        AmmoAssemblyRecipe recipe = holder.value();
        if (!recipe.casing.test(casing) || !recipe.projectile.test(projectile) || !recipe.gunpowder.test(items.getStackInSlot(GUNPOWDER)))
            return null;
        ItemStack round = AmmoAssemblyRecipe.output(recipe.ammoId, recipe.count);
        return !round.isEmpty() && fits(round) ? holder : null;
    }

    private void finishRound() {
        ItemStack out = items.getStackInSlot(OUTPUT);
        items.setStackInSlot(OUTPUT, out.isEmpty() ? workRound : out.copyWithCount(out.getCount() + workRound.getCount()));
        lastRound = workRound.copyWithCount(1);
        workCasing = workProjectile = workGunpowder = workRound = ItemStack.EMPTY;
        level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.6f, 1.3f);
    }

    // ---- menu ----

    /** The step the press is at, for the screen. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return step();
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 1;
        }
    };

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.immersive_munitions.reloading_press");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ReloadingPressMenu(id, inventory, items, data, this);
    }

    public boolean stillValid(Player player) {
        return !isRemoved() && Container.stillValidBlockEntity(this, player);
    }

    // ---- saving and syncing (the renderer shows the boxes, the hopper, the seated case and the turret) ----

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        turns = tag.getInt("Turns");
        if (tag.contains("PullStart")) pullStart = tag.getLong("PullStart");
        workCasing = ItemStack.parseOptional(registries, tag.getCompound("WorkCasing"));
        workProjectile = ItemStack.parseOptional(registries, tag.getCompound("WorkProjectile"));
        workGunpowder = ItemStack.parseOptional(registries, tag.getCompound("WorkGunpowder"));
        workRound = ItemStack.parseOptional(registries, tag.getCompound("WorkRound"));
        lastRound = ItemStack.parseOptional(registries, tag.getCompound("LastRound"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Turns", turns);
        tag.put("WorkCasing", workCasing.saveOptional(registries));
        tag.put("WorkProjectile", workProjectile.saveOptional(registries));
        tag.put("WorkGunpowder", workGunpowder.saveOptional(registries));
        tag.put("WorkRound", workRound.saveOptional(registries));
        tag.put("LastRound", lastRound.saveOptional(registries));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putLong("PullStart", pullStart);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
