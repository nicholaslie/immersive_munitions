package dev.immersive_munitions.client;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.ModBlueprintBook;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only setup: the in-game config screen (Mods → Immersive Munitions → Config, NeoForge's own), and the Blueprint
 * Book's "reading" item property, 1 while its screen is open (the item model then shows the open book in hand).
 */
@Mod(value = ImmersiveMunitions.MODID, dist = Dist.CLIENT)
public final class ImmersiveMunitionsClient {
    public ImmersiveMunitionsClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ImmersiveMunitionsClient::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModBlueprintBook.ITEM.get(),
                ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "reading"),
                (stack, level, entity, seed) -> Boolean.TRUE.equals(stack.get(ModBlueprintBook.READING.get())) ? 1 : 0));
    }
}
