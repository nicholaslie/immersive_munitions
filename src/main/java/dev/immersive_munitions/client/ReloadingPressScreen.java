package dev.immersive_munitions.client;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.press.ReloadingPressMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Reloading Press's screen (textures/gui/reloading_press.png, from art/gui/PressGui.java): casings and projectiles,
 * gunpowder under a glass gauge that shows how much is loaded, an arrow that fills in brass as the round's four steps
 * are done (one per pull of the lever), and the finished rounds.
 */
public class ReloadingPressScreen extends AbstractContainerScreen<ReloadingPressMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "textures/gui/reloading_press.png");
    private static final String LANG = "gui.immersive_munitions.reloading_press";
    // matching art/gui/PressGui.java
    private static final int GAUGE_X = 60, GAUGE_Y = 20, GAUGE_W = 12, GAUGE_H = 21;
    private static final int ARROW_X = 86, ARROW_Y = 35, STEPS_Y = 51;
    private static final int FILL_U = 176, ARROW_FILL_V = 0, POWDER_V = 4, STEP_V = 30;
    private static final int TITLE_COLOUR = 0x1f1f1f, STEP_COLOUR = 0xd0d0d0;

    public ReloadingPressScreen(ReloadingPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 168;
        titleLabelY = 9;
        inventoryLabelY = 75;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int x = mouseX - leftPos, y = mouseY - topPos;
        if (x >= GAUGE_X - 1 && x < GAUGE_X + GAUGE_W + 1 && y >= GAUGE_Y - 1 && y < GAUGE_Y + GAUGE_H + 1) {
            ItemStack powder = menu.gunpowder();
            graphics.renderTooltip(font, Component.translatable(LANG + ".gunpowder", powder.getCount()), mouseX, mouseY);
        } else if (x >= ARROW_X - 2 && x < ARROW_X + 30 && y >= ARROW_Y && y < STEPS_Y + 18) {
            graphics.renderComponentTooltip(font, List.of(Component.translatable(LANG + ".steps"),
                    Component.translatable(LANG + ".steps.hint").withStyle(s -> s.withColor(0xa0a0a0))), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        // the gauge: the gunpowder slot's stack, as a share of a full stack
        ItemStack powder = menu.gunpowder();
        int level = powder.isEmpty() ? 0 : Math.max(1, GAUGE_H * powder.getCount() / powder.getMaxStackSize());
        if (level > 0) graphics.blit(TEXTURE, x + GAUGE_X, y + GAUGE_Y + GAUGE_H - level, FILL_U, POWDER_V + GAUGE_H - level, GAUGE_W, level);
        // the round's progress: the arrow fills in brass, a step lights for each pull done
        int step = menu.step();
        if (step > 0) graphics.blit(TEXTURE, x + ARROW_X, y + ARROW_Y + 4, FILL_U, ARROW_FILL_V, step * 22 / 4, 2);
        for (int i = 0; i < step; i++) graphics.blit(TEXTURE, x + ARROW_X - 2 + i * 8, y + STEPS_Y, FILL_U, STEP_V, 7, 7);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TITLE_COLOUR, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xe8dcc4, false);
        graphics.drawString(font, Component.translatable(LANG + ".step", menu.step()), ARROW_X - 1, STEPS_Y + 10, STEP_COLOUR, false);
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = net.neoforged.api.distmarker.Dist.CLIENT, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @net.neoforged.bus.api.SubscribeEvent
        public static void onRegisterScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
            event.register(dev.immersive_munitions.registry.ModReloadingPress.MENU.get(), ReloadingPressScreen::new);
        }
    }
}
