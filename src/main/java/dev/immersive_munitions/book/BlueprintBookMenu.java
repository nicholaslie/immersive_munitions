package dev.immersive_munitions.book;

import blusunrize.immersiveengineering.common.register.IEItems;
import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Blueprint Binder's screen: one slot for each registered blueprint type (from the loaded blueprint recipes), named,
 * that takes only that blueprint, one each; then the player's inventory. Backed by a placed book's block entity or the
 * book in the player's hand, whose inventory slot is then locked. The type list is worked out on the server and sent
 * with the screen, so both sides lay it out the same.
 */
public class BlueprintBookMenu extends AbstractContainerMenu {
    private final BlueprintStorage storage;
    private final BookIndex index;
    private final List<String> types;
    private final boolean[] shown;   // index slots the screen has scrolled into view (all, on the server)

    /** Client side: the index comes from the server. */
    public static BlueprintBookMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buf) {
        return new BlueprintBookMenu(id, inventory, new ClientStorage(), BookIndex.read(buf), -1);
    }

    /** @param lockedSlot the player's inventory slot holding the book that's open, or -1 for a placed book */
    public BlueprintBookMenu(int id, Inventory inventory, BlueprintStorage storage, BookIndex index, int lockedSlot) {
        super(ModBlueprintBook.MENU.get(), id);
        this.storage = storage;
        this.index = index;
        this.types = index.types();
        BookLayout layout = BookLayout.of(index, Integer.MAX_VALUE);
        BookLayout.Placement placement = layout.place(0);
        this.shown = new boolean[types.size()];
        java.util.Arrays.fill(shown, true);
        storage.startOpen(inventory.player);
        Container pages = new Pages();
        for (int i = 0; i < this.types.size(); i++) {
            String type = this.types.get(i);
            int slot = i;
            addSlot(new Slot(pages, i, placement.slotX()[i], placement.slotY()[i]) {
                @Override
                public boolean isActive() {
                    return shown[slot];
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isBlueprint(stack, type);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(lockable(inventory, col + row * 9 + 9, layout.inventoryLeft() + col * 18, layout.inventorySlotsTop() + row * 18, lockedSlot));
        for (int col = 0; col < 9; col++)
            addSlot(lockable(inventory, col, layout.inventoryLeft() + col * 18, layout.inventorySlotsTop() + 58, lockedSlot));
    }

    public List<String> types() {
        return types;
    }

    public BookIndex index() {
        return index;
    }

    /** The screen hides index slots scrolled out of view, so they're neither drawn nor clicked. */
    public void setShown(int slot, boolean show) {
        shown[slot] = show;
    }

    public BlueprintStorage storage() {
        return storage;
    }

    private static Slot lockable(Inventory inventory, int index, int x, int y, int lockedSlot) {
        if (index != lockedSlot) return new Slot(inventory, index, x, y);
        return new Slot(inventory, index, x, y) {
            @Override
            public boolean mayPickup(Player player) {
                return false;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        };
    }

    /** A blueprint's type, its "blueprint" NBT string (IE's EngineersBlueprintItem). */
    public static String blueprintType(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getString("blueprint") : "";
    }

    public static boolean isBlueprint(ItemStack stack) {
        return stack.is(IEItems.Misc.BLUEPRINT.asItem());
    }

    public static boolean isBlueprint(ItemStack stack, String type) {
        return isBlueprint(stack) && type.equals(blueprintType(stack));
    }

    @Override
    public boolean stillValid(Player player) {
        return storage.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int pages = types.size();
        if (index < pages) {
            if (!moveItemStackTo(stack, pages, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // into its own type's slot, if the book has one and it's free
            int target = isBlueprint(stack) ? types.indexOf(blueprintType(stack)) : -1;
            if (target < 0 || !moveItemStackTo(stack, target, target + 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        storage.stopOpen(player);
    }

    /** The type slots as a container, read from and written through to the storage by type. */
    private final class Pages implements Container {
        @Override
        public int getContainerSize() {
            return types.size();
        }

        @Override
        public boolean isEmpty() {
            return types.stream().allMatch(t -> storage.contents().get(t).isEmpty());
        }

        @Override
        public ItemStack getItem(int slot) {
            return storage.contents().get(types.get(slot));
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            setItem(slot, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return removeItem(slot, 1);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            storage.setContents(storage.contents().with(types.get(slot), stack.copy()));
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {}

        @Override
        public boolean stillValid(Player player) {
            return storage.stillValid(player);
        }

        @Override
        public void clearContent() {
            storage.setContents(BookContents.EMPTY);
        }
    }

    /** The client's copy: the server sends each slot's contents. */
    private static final class ClientStorage implements BlueprintStorage {
        private BookContents contents = BookContents.EMPTY;

        @Override
        public BookContents contents() {
            return contents;
        }

        @Override
        public void setContents(BookContents contents) {
            this.contents = contents;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
