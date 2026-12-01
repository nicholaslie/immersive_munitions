package dev.immersive_munitions.client;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.book.HeldBook;
import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only setup for the Blueprint Binder and the Turret Press: their screens, and its "reading" item property, 1 while its screen is open (the
 * item model then shows the open book in hand). (Forge 1.20.1 has no built-in config screen; mods like Configured edit
 * the config.)
 */
@Mod.EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ImmersiveMunitionsClient {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModBlueprintBook.MENU.get(), BlueprintBookScreen::new);
            MenuScreens.register(dev.immersive_munitions.registry.ModReloadingPress.MENU.get(), ReloadingPressScreen::new);
            ItemProperties.register(ModBlueprintBook.ITEM.get(), new ResourceLocation(ImmersiveMunitions.MODID, "reading"),
                    (stack, level, entity, seed) -> HeldBook.isReading(stack) ? 1 : 0);
        });
    }

    private ImmersiveMunitionsClient() {}
}
