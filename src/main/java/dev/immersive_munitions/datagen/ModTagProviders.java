package dev.immersive_munitions.datagen;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.AmmoComponentItems;
import dev.immersive_munitions.registry.ModBlocks;
import dev.immersive_munitions.registry.ModItems;
import dev.immersive_munitions.registry.ModReloadingPress;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** The c: material tags for zinc and brass, mining tags (the Turret Press too), and our projectiles tag. */
public final class ModTagProviders {
    static TagKey<Block> block(String id) { return TagKey.create(Registries.BLOCK, ResourceLocation.parse(id)); }
    static TagKey<Item> item(String id) { return TagKey.create(Registries.ITEM, ResourceLocation.parse(id)); }

    /** The block tags, each copied to the item tag of the same name. */
    static final List<String> SHARED = List.of("c:ores/zinc", "c:ores", "c:ores_in_ground/stone", "c:ores_in_ground/deepslate",
            "c:ore_rates/singular", "c:storage_blocks/zinc", "c:storage_blocks/brass", "c:storage_blocks/raw_zinc", "c:storage_blocks");

    public static class Blocks extends BlockTagsProvider {
        public Blocks(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper files) {
            super(output, registries, ImmersiveMunitions.MODID, files);
        }

        @Override
        protected void addTags(HolderLookup.Provider registries) {
            Block ore = ModBlocks.ZINC_ORE.get(), deepslate = ModBlocks.DEEPSLATE_ZINC_ORE.get();
            tag(block("c:ores/zinc")).add(ore, deepslate);
            tag(block("c:ores")).addTag(block("c:ores/zinc"));
            tag(block("c:ores_in_ground/stone")).add(ore);
            tag(block("c:ores_in_ground/deepslate")).add(deepslate);
            tag(block("c:ore_rates/singular")).add(ore, deepslate);
            tag(block("c:storage_blocks/zinc")).add(ModBlocks.ZINC_BLOCK.get());
            tag(block("c:storage_blocks/brass")).add(ModBlocks.BRASS_BLOCK.get());
            tag(block("c:storage_blocks/raw_zinc")).add(ModBlocks.RAW_ZINC_BLOCK.get());
            tag(block("c:storage_blocks")).addTags(block("c:storage_blocks/zinc"), block("c:storage_blocks/brass"), block("c:storage_blocks/raw_zinc"));
            Block[] all = {ore, deepslate, ModBlocks.RAW_ZINC_BLOCK.get(), ModBlocks.ZINC_BLOCK.get(), ModBlocks.BRASS_BLOCK.get()};
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(all).add(ModReloadingPress.BLOCK.get());
            tag(BlockTags.NEEDS_STONE_TOOL).add(all);
        }
    }

    public static class Items extends ItemTagsProvider {
        public Items(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                     CompletableFuture<TagsProvider.TagLookup<Block>> blockTags, ExistingFileHelper files) {
            super(output, registries, blockTags, ImmersiveMunitions.MODID, files);
        }

        @Override
        protected void addTags(HolderLookup.Provider registries) {
            for (String t : SHARED) copy(block(t), item(t));
            tag(item("c:ingots/zinc")).add(ModItems.ZINC_INGOT.get());
            tag(item("c:ingots/brass")).add(ModItems.BRASS_INGOT.get());
            tag(item("c:ingots")).addTags(item("c:ingots/zinc"), item("c:ingots/brass"));
            tag(item("c:nuggets/zinc")).add(ModItems.ZINC_NUGGET.get());
            tag(item("c:nuggets/brass")).add(ModItems.BRASS_NUGGET.get());
            tag(item("c:nuggets")).addTags(item("c:nuggets/zinc"), item("c:nuggets/brass"));
            tag(item("c:dusts/zinc")).add(ModItems.ZINC_DUST.get());
            tag(item("c:dusts")).addTag(item("c:dusts/zinc"));
            tag(item("c:raw_materials/zinc")).add(ModItems.RAW_ZINC.get());
            tag(item("c:raw_materials")).addTag(item("c:raw_materials/zinc"));
            tag(item("c:plates/brass")).add(ModItems.BRASS_PLATE.get());
            tag(item("c:plates")).addTag(item("c:plates/brass"));

            // every projectile, Zero Contact's variants included
            var projectiles = tag(item(ImmersiveMunitions.MODID + ":projectiles"));
            AmmoComponentItems.PROJECTILES.values().forEach(p -> projectiles.add(p.get()));
            AmmoComponentItems.ZERO_CONTACT_PROJECTILES.values().forEach(p -> projectiles.add(p.get()));
        }
    }

    private ModTagProviders() {}
}
