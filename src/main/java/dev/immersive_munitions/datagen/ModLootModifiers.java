package dev.immersive_munitions.datagen;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.compat.RemovedWeaponLoot;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.data.GlobalLootModifierProvider;

/** Takes the removed IE items out of generated loot (RemovedWeaponLoot; it checks the config itself). */
public class ModLootModifiers extends GlobalLootModifierProvider {
    public ModLootModifiers(PackOutput output) {
        super(output, ImmersiveMunitions.MODID);
    }

    @Override
    protected void start() {
        add("remove_ie_weapons", new RemovedWeaponLoot.Modifier(new LootItemCondition[0]));
    }
}
