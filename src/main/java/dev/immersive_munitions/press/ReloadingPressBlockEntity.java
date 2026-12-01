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
 * The Reloading Press: casings, projectiles and gunpowder in, finished rounds out, one turret step per pull of its
 * lever. Like a real auto-indexing turret press, a round takes four pulls: size and prime, drop the powder, seat the
 * bullet, crimp. Each pull takes PULL_TICKS whoever (or whatever redstone) pulls it, and a round costs what it costs in
 * the Ammunition Assembler (its recipes decide what a casing and projectile make). It's filled and emptied by hand,
 * through its screen: redstone can work the lever, but someone has to come back to restock it and take the rounds.
 */
public class ReloadingPressBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CASING = 0, PROJECTILE = 1, GUNPOWDER = 2, OUTPUT = 3, SLOTS = 4;
    public static final int STEPS = 4, PULL_TICKS = 10;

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

    /** One pull: the turret's next step, or nothing if the press is mid-pull or can't make a round. */
    public boolean pull() {
        Level level = getLevel();
        if (level == null || level.isClientSide) return false;
        long now = level.getGameTime();
        if (now < pullStart + PULL_TICKS) return false;
        RecipeHolder<AmmoAssemblyRecipe> recipe = roundRecipe();
        if (recipe == null) {
            level.playSound(null, worldPosition, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 0.5f, 1.4f);
            return false;
        }
        pullStart = now;
        turns++;
        level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.35f, 1.6f);
        if (step() == 0) finishRound(recipe.value());   // the fourth pull: crimped, the round comes off
        changed();
        return true;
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
        // room for the round: the output slot takes nothing from outside (isItemValid), so check it directly
        ItemStack round = AmmoAssemblyRecipe.output(recipe.ammoId, recipe.count), out = items.getStackInSlot(OUTPUT);
        boolean fits = out.isEmpty() || (ItemStack.isSameItemSameComponents(out, round) && out.getCount() + round.getCount() <= out.getMaxStackSize());
        return !round.isEmpty() && fits ? holder : null;
    }

    private void finishRound(AmmoAssemblyRecipe recipe) {
        items.extractItem(CASING, recipe.casing.getCount(), false);
        items.extractItem(PROJECTILE, recipe.projectile.getCount(), false);
        items.extractItem(GUNPOWDER, recipe.gunpowder.getCount(), false);
        ItemStack round = AmmoAssemblyRecipe.output(recipe.ammoId, recipe.count);
        ItemStack out = items.getStackInSlot(OUTPUT);
        items.setStackInSlot(OUTPUT, out.isEmpty() ? round : out.copyWithCount(out.getCount() + round.getCount()));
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
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Turns", turns);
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
