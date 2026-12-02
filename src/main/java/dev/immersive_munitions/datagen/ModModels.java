package dev.immersive_munitions.datagen;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.ModBlocks;
import dev.immersive_munitions.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Zinc and brass block states and models. The storage blocks are plain cubes of their texture; the ores use the
 * two-layer overlay models (models/block/zinc_ore.json and deepslate_zinc_ore.json, over Minecraft's stone or
 * deepslate), which are written by hand. The ammo items' models come from art/labels/Labels.java.
 */
public final class ModModels {
    public static class BlockStates extends BlockStateProvider {
        public BlockStates(PackOutput output, ExistingFileHelper files) {
            super(output, ImmersiveMunitions.MODID, files);
        }

        @Override
        protected void registerStatesAndModels() {
            for (DeferredHolder<Block, Block> b : List.of(ModBlocks.RAW_ZINC_BLOCK, ModBlocks.ZINC_BLOCK, ModBlocks.BRASS_BLOCK))
                simpleBlockWithItem(b.get(), cubeAll(b.get()));
            for (DeferredHolder<Block, Block> ore : List.of(ModBlocks.ZINC_ORE, ModBlocks.DEEPSLATE_ZINC_ORE))
                simpleBlockWithItem(ore.get(), models().getExistingFile(modLoc("block/" + ore.getId().getPath())));
        }
    }

    public static class Items extends ItemModelProvider {
        public Items(PackOutput output, ExistingFileHelper files) {
            super(output, ImmersiveMunitions.MODID, files);
        }

        @Override
        protected void registerModels() {
            for (var item : List.of(ModItems.RAW_ZINC, ModItems.ZINC_INGOT, ModItems.ZINC_NUGGET, ModItems.ZINC_DUST,
                    ModItems.BRASS_INGOT, ModItems.BRASS_NUGGET, ModItems.BRASS_PLATE))
                basicItem(item.get());
        }
    }

    private ModModels() {}
}
