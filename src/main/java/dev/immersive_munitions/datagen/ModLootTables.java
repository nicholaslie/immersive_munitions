package dev.immersive_munitions.datagen;

import dev.immersive_munitions.registry.ModBlocks;
import dev.immersive_munitions.registry.ModBlueprintBook;
import dev.immersive_munitions.registry.ModItems;
import dev.immersive_munitions.registry.ModReloadingPress;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyNameFunction;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;
import java.util.Set;

/** Block drops: the zinc ores drop raw zinc (fortune applies), the rest themselves; the binder keeps its blueprints. */
public class ModLootTables extends BlockLootSubProvider {
    public ModLootTables() {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
        add(ModBlocks.ZINC_ORE.get(), b -> createOreDrop(b, ModItems.RAW_ZINC.get()));
        add(ModBlocks.DEEPSLATE_ZINC_ORE.get(), b -> createOreDrop(b, ModItems.RAW_ZINC.get()));
        dropSelf(ModBlocks.RAW_ZINC_BLOCK.get());
        dropSelf(ModBlocks.ZINC_BLOCK.get());
        dropSelf(ModBlocks.BRASS_BLOCK.get());
        dropSelf(ModReloadingPress.BLOCK.get());
        // the Blueprint Binder keeps its name and the blueprints in it, like a shulker box
        add(ModBlueprintBook.BLOCK.get(), b -> LootTable.lootTable().withPool(applyExplosionCondition(b, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(b)
                        .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))
                        .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY).copy("Blueprints", "BlockEntityTag.Blueprints"))))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return List.of(ModBlocks.ZINC_ORE.get(), ModBlocks.DEEPSLATE_ZINC_ORE.get(), ModBlocks.RAW_ZINC_BLOCK.get(),
                ModBlocks.ZINC_BLOCK.get(), ModBlocks.BRASS_BLOCK.get(), ModReloadingPress.BLOCK.get(), ModBlueprintBook.BLOCK.get());
    }
}
