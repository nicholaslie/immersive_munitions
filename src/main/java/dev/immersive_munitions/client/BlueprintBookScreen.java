package dev.immersive_munitions.client;

import blusunrize.immersiveengineering.api.crafting.BlueprintCraftingRecipe;
import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.book.BlueprintBookMenu;
import dev.immersive_munitions.book.BookLayout;
import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The Blueprint Binder's screen, a drafting table: pale vellum with a faint grid and a ruler along its head. The index
 * lists the blueprint types by mod, a standard slot each with no label: a held blueprint shows as itself, an empty slot
 * as a greyed blueprint in a dashed outline (hovering it names the type). A double rule, then the inventory. The vellum
 * comes from textures/gui/blueprint_book.png (art/gui/BookGui.java); the rest is drawn here. If the index doesn't fit
 * the window, it scrolls by whole lines (mouse wheel, or the scrollbar beside it), moving the slots (Slot.x/y are
 * opened by the access transformer) and hiding those out of view.
 */
public class BlueprintBookScreen extends AbstractContainerScreen<BlueprintBookMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "textures/gui/blueprint_book.png");
    private static final int TEX = 512;
    // texture region (art/gui/BookGui.java): vellum, its grid every 8 pixels
    private static final int VELLUM_U = 0, VELLUM_H = 400, GRID = 8;
    private static final int MARGIN = 8, THUMB = 15;

    private static final int EDGE = 0xFF5C594F, LIGHT = 0xFFFDFCF7, SHADE = 0xFF8F8B7C;
    private static final int TITLE = 0x1F3F74, INK = 0x2655A1, RULE = 0xFF8FB0DE;
    // a standard Minecraft slot, and an empty index slot's greying and dashed outline
    private static final int SLOT_DARK = 0xFF373737, SLOT = 0xFF8B8B8B, SLOT_LIGHT = 0xFFFFFFFF, GHOST = 0x998B8B8B, DASH = 0xFFC6C6C6;
    private static final int THUMB_FILL = 0xFFC6C6C6;

    private final List<Component> names = new ArrayList<>();
    private final List<ItemStack> ghosts = new ArrayList<>();
    private BookLayout layout;
    private BookLayout.Placement placement;
    private int first;            // the first index line in view
    private boolean dragging;

    public BlueprintBookScreen(BlueprintBookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        for (String type : menu.types()) {
            names.add(typeName(type));
            ghosts.add(BlueprintCraftingRecipe.getTypedBlueprint(type));
        }
    }

    /** IE's own name for a blueprint type, or the type made readable if nothing names it. */
    static Component typeName(String type) {
        String key = "desc.immersiveengineering.info.blueprint." + type;
        if (Language.getInstance().has(key)) return Component.translatable(key);
        String spaced = type.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ');
        return Component.literal(Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1));
    }

    /** A group's heading: the mod's name. */
    static Component groupName(String group) {
        String key = "gui.immersive_munitions.blueprint_book.group." + group;
        if (Language.getInstance().has(key)) return Component.translatable(key);
        return ModList.get().getModContainerById(group)
                .map(c -> (Component) Component.literal(c.getModInfo().getDisplayName()))
                .orElse(Component.literal(group));
    }

    // ---- layout and scrolling ----

    @Override
    protected void init() {
        // the index gets what's left of the window's height after the title, the band and the inventory
        int maxView = height - 2 * MARGIN - BookLayout.FIRST_HEADER - BookLayout.BAND - BookLayout.INVENTORY_HEIGHT;
        layout = BookLayout.of(menu.index(), maxView);
        imageWidth = layout.width();
        imageHeight = layout.height();
        inventoryLabelX = layout.inventoryLeft();
        super.init();
        scrollTo(first);
    }

    private void scrollTo(int line) {
        first = layout.clampFirst(line);
        placement = layout.place(first);
        int types = names.size();
        for (int i = 0; i < types; i++) {
            Slot slot = menu.slots.get(i);
            boolean visible = placement.visible(i);
            menu.setShown(i, visible);
            if (visible) {
                slot.x = placement.slotX()[i];
                slot.y = placement.slotY()[i];
            }
        }
        for (int j = 0; j < 36; j++) {   // the inventory: 3 rows, then the hotbar
            Slot slot = menu.slots.get(types + j);
            int row = j < 27 ? j / 9 : 3;
            slot.x = layout.inventoryLeft() + (j % 9) * 18;
            slot.y = layout.inventorySlotsTop() + row * 18 + (row == 3 ? 4 : 0);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (layout.scrolls() && scrollY != 0) {
            scrollTo(first - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean overBar(double mouseX, double mouseY) {
        double x = mouseX - leftPos, y = mouseY - topPos;
        return layout.scrolls() && x >= BookLayout.BAR_X && x < BookLayout.BAR_X + BookLayout.BAR_WIDTH
                && y >= layout.barTop() && y < layout.barTop() + layout.barHeight();
    }

    private void dragTo(double mouseY) {
        double t = (mouseY - topPos - layout.barTop() - THUMB / 2.0) / (layout.barHeight() - THUMB);
        scrollTo((int) Math.round(Math.max(0, Math.min(1, t)) * layout.maxFirst()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && overBar(mouseX, mouseY)) {
            dragging = true;
            dragTo(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            dragTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging && button == 0) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        // an empty slot: the type's full name
        int i = typeAt(mouseX - leftPos, mouseY - topPos);
        if (i >= 0 && menu.getCarried().isEmpty() && !menu.slots.get(i).hasItem())
            graphics.renderTooltip(font, names.get(i), mouseX, mouseY);
    }

    private int typeAt(int x, int y) {
        for (int i = 0; i < names.size(); i++) {
            if (!placement.visible(i)) continue;
            int sx = placement.slotX()[i], sy = placement.slotY()[i];
            if (x >= sx - 1 && x < sx + 17 && y >= sy - 1 && y < sy + 17) return i;
        }
        return -1;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        // the vellum in a thin dark outline, lit top and left, a ruler's ticks along its head
        graphics.fill(x + 1, y, x + w - 1, y + h, EDGE);
        graphics.fill(x, y + 1, x + w, y + h - 1, EDGE);
        tiled(graphics, x + 1, y + 1, VELLUM_U, w - 2, h - 2, VELLUM_H);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, LIGHT);
        graphics.fill(x + 1, y + 1, x + 2, y + h - 1, LIGHT);
        graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, SHADE);
        graphics.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, SHADE);
        for (int tx = x + 4; tx < x + w - 4; tx += 2) graphics.fill(tx, y + 3, tx + 1, y + (((tx - x) % 10 == 4) ? 5 : 4), SHADE);

        // the index's slots in view: a held blueprint as itself, an empty slot greyed in a dashed outline
        for (int i = 0; i < names.size(); i++) {
            if (!placement.visible(i)) continue;
            int sx = x + placement.slotX()[i], sy = y + placement.slotY()[i];
            slot(graphics, sx, sy);
            if (!menu.slots.get(i).hasItem()) {
                graphics.renderFakeItem(ghosts.get(i), sx, sy);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(sx, sy, sx + 16, sy + 16, GHOST);
                for (int d = 1; d < 15; d += 3) {
                    graphics.fill(sx + d, sy + 1, sx + d + 2, sy + 2, DASH);
                    graphics.fill(sx + d, sy + 14, sx + d + 2, sy + 15, DASH);
                    graphics.fill(sx + 1, sy + d, sx + 2, sy + d + 2, DASH);
                    graphics.fill(sx + 14, sy + d, sx + 15, sy + d + 2, DASH);
                }
                graphics.pose().popPose();
            }
        }
        if (layout.scrolls()) scrollbar(graphics, x + BookLayout.BAR_X, y + layout.barTop());

        // a double rule between the index and the inventory
        int band = y + layout.indexBottom();
        graphics.fill(x + 4, band + 3, x + w - 4, band + 4, SHADE);
        graphics.fill(x + 4, band + 4, x + w - 4, band + 5, LIGHT);

        // the inventory's slots
        for (int row = 0; row < 4; row++)
            for (int col = 0; col < 9; col++)
                slot(graphics, x + layout.inventoryLeft() + col * 18, y + layout.inventorySlotsTop() + row * 18 + (row == 3 ? 4 : 0));
    }

    /** A standard Minecraft slot around the 16x16 at (x, y): shadow above and left, light below and right. */
    private static void slot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, SLOT_LIGHT);
        graphics.fill(x - 1, y - 1, x + 16, y + 16, SLOT_DARK);
        graphics.fill(x, y, x + 16, y + 16, SLOT);
    }

    /** A standard sunken track with a raised grey thumb, where the first line in view sits in the whole index. */
    private void scrollbar(GuiGraphics graphics, int x, int y) {
        int w = BookLayout.BAR_WIDTH, h = layout.barHeight();
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, SLOT_LIGHT);
        graphics.fill(x - 1, y - 1, x + w, y + h, SLOT_DARK);
        graphics.fill(x, y, x + w, y + h, SLOT);
        int ty = y + (layout.maxFirst() == 0 ? 0 : (h - THUMB) * first / layout.maxFirst());
        graphics.fill(x, ty, x + w, ty + THUMB, THUMB_FILL);
        graphics.fill(x, ty, x + w, ty + 1, SLOT_LIGHT);
        graphics.fill(x, ty, x + 1, ty + THUMB, SLOT_LIGHT);
        graphics.fill(x, ty + THUMB - 1, x + w, ty + THUMB, SHADE);
        graphics.fill(x + w - 1, ty, x + w, ty + THUMB, SHADE);
        for (int gy = ty + 5; gy <= ty + 9; gy += 2) graphics.fill(x + 2, gy, x + w - 2, gy + 1, SHADE);   // grip lines
    }

    /** Draws a texture column w x h from (u, 0), repeating it down in whole grid cells if it's taller than the piece. */
    private static void tiled(GuiGraphics graphics, int x, int y, int u, int w, int h, int pieceH) {
        int step = pieceH - pieceH % GRID;
        for (int dy = 0; dy < h; dy += step)
            graphics.blit(TEXTURE, x, y + dy, u, 0, w, Math.min(step, h - dy), TEX, TEX);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, BookLayout.LEFT, 8, TITLE, false);
        int right = layout.scrolls() ? BookLayout.BAR_X - 4 : imageWidth - 9;
        for (BookLayout.Header header : placement.headers()) {
            Component name = groupName(header.group());
            graphics.drawString(font, name, BookLayout.LEFT, header.y() + 1, INK, false);
            int rx = BookLayout.LEFT + font.width(name) + 4;
            if (rx < right) graphics.fill(rx, header.y() + 4, right, header.y() + 5, RULE);
        }
        // "Inventory" with a dimension line after it
        int iy = layout.inventoryTop(), left = layout.inventoryLeft(), end = left + 9 * 18 - 1;
        graphics.drawString(font, playerInventoryTitle, left, iy + 2, INK, false);
        int lx = left + font.width(playerInventoryTitle) + 4;
        graphics.fill(lx, iy + 6, end, iy + 7, RULE);
        graphics.fill(lx, iy + 4, lx + 1, iy + 9, RULE);
        graphics.fill(end - 1, iy + 4, end, iy + 9, RULE);
    }

    @EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void onRegisterScreens(RegisterMenuScreensEvent event) {
            event.register(ModBlueprintBook.MENU.get(), BlueprintBookScreen::new);
        }
    }
}
