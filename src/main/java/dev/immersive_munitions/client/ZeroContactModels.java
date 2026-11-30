package dev.immersive_munitions.client;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.compat.ZeroContactCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.Map;

/**
 * With our icon pack on, Zero Contact's ammo variants (zerocontact:9x19ap, ...) look like our rounds: the plain round
 * in the world (dropped, held, on the Ammunition Assembler's belt) and the labeled icon in inventories, like TaCZ's
 * rounds. Zero Contact ships its models in a resource pack pinned above ours, so a file in our pack can't replace
 * them; they're swapped when the models bake instead (a pack change reloads them). Our models are
 * models/item/zerocontact/ and models/item/zerocontact/labeled/, written by art/labels/Labels.java.
 */
@EventBusSubscriber(modid = ImmersiveMunitions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ZeroContactModels {
    private static ModelResourceLocation round(String variant, boolean labeled) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID,
                "item/zerocontact/" + (labeled ? "labeled/" : "") + variant));
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        if (!ZeroContactCompat.enabled()) return;
        for (ZeroContactCompat.Variant v : ZeroContactCompat.VARIANTS) {
            event.register(round(v.id(), false));
            event.register(round(v.id(), true));
        }
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        if (!ZeroContactCompat.enabled()) return;
        if (!Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains(BundledAmmoResourcePack.PACK_ID)) return;
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        BakedModel missing = models.get(ModelBakery.MISSING_MODEL_VARIANT);
        for (ZeroContactCompat.Variant v : ZeroContactCompat.VARIANTS) {
            ModelResourceLocation key = ModelResourceLocation.inventory(v.item());
            BakedModel plain = models.get(round(v.id(), false)), labeled = models.get(round(v.id(), true));
            if (!models.containsKey(key) || plain == null || labeled == null || plain == missing || labeled == missing) continue;
            models.put(key, new LabeledItemModels.GuiSwap(plain, labeled));
        }
    }

    private ZeroContactModels() {}
}
