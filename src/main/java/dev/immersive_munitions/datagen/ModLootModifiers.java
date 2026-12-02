package dev.immersive_munitions.datagen;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.compat.RemovedWeaponLoot;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

import java.util.concurrent.CompletableFuture;

/** Takes the removed IE items out of generated loot (RemovedWeaponLoot; it checks the config itself). */
public class ModLootModifiers extends GlobalLootModifierProvider {
    public ModLootModifiers(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ImmersiveMunitions.MODID);
    }

    @Override
    protected void start() {
        add("remove_ie_weapons", new RemovedWeaponLoot.Modifier(new LootItemCondition[0]));
    }
}
