package dev.immersive_munitions.press;

import dev.immersive_munitions.registry.ModReloadingPress;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/**
 * The Reloading Press's screen: casings, projectiles and gunpowder in, rounds out, and the step its turret is at.
 * Slot positions must match art/gui/PressGui.java.
 */
public class ReloadingPressMenu extends AbstractContainerMenu {
    public static final int CASING_X = 30, CASING_Y = 24, PROJECTILE_X = 30, PROJECTILE_Y = 50;
    public static final int GUNPOWDER_X = 58, GUNPOWDER_Y = 50, OUTPUT_X = 128, OUTPUT_Y = 36;

    private final ContainerData data;
    @Nullable private final ReloadingPressBlockEntity press;

    /** Client side: an empty copy, filled by the server's slot updates. */
    public static ReloadingPressMenu fromNetwork(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return new ReloadingPressMenu(id, inventory, new ItemStackHandler(ReloadingPressBlockEntity.SLOTS), new SimpleContainerData(1), null);
    }

    public ReloadingPressMenu(int id, Inventory inventory, IItemHandler items, ContainerData data, @Nullable ReloadingPressBlockEntity press) {
        super(ModReloadingPress.MENU.get(), id);
        this.data = data;
        this.press = press;
        addSlot(new Input(items, ReloadingPressBlockEntity.CASING, CASING_X, CASING_Y));
        addSlot(new Input(items, ReloadingPressBlockEntity.PROJECTILE, PROJECTILE_X, PROJECTILE_Y));
        addSlot(new Input(items, ReloadingPressBlockEntity.GUNPOWDER, GUNPOWDER_X, GUNPOWDER_Y));
        addSlot(new SlotItemHandler(items, ReloadingPressBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 85 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 143));
        addDataSlots(data);
    }

    // an input slot: takes what its press slot takes (checked against the press's recipes on the server)
    private static final class Input extends SlotItemHandler {
        Input(IItemHandler items, int index, int x, int y) {
            super(items, index, x, y);
        }
    }

    /** How many of the round's four steps are done. */
    public int step() {
        return data.get(0);
    }

    /** The gunpowder slot's stack, for the hopper gauge. */
    public ItemStack gunpowder() {
        return slots.get(ReloadingPressBlockEntity.GUNPOWDER).getItem();
    }

    @Override
    public boolean stillValid(Player player) {
        return press == null || press.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int press = ReloadingPressBlockEntity.SLOTS;
        if (index < press) {
            if (!moveItemStackTo(stack, press, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, ReloadingPressBlockEntity.OUTPUT, false)) return ItemStack.EMPTY;   // into whichever input takes it
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
