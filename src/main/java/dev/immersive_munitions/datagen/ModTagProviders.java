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
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** The forge: material tags for zinc and brass, mining tags (the Turret Press too), and our projectiles tag. */
public final class ModTagProviders {
    static TagKey<Block> block(String id) { return TagKey.create(Registries.BLOCK, new ResourceLocation(id)); }
    static TagKey<Item> item(String id) { return TagKey.create(Registries.ITEM, new ResourceLocation(id)); }

    /** The block tags, each copied to the item tag of the same name. */
    static final List<String> SHARED = List.of("forge:ores/zinc", "forge:ores", "forge:ores_in_ground/stone", "forge:ores_in_ground/deepslate",
            "forge:ore_rates/singular", "forge:storage_blocks/zinc", "forge:storage_blocks/brass", "forge:storage_blocks/raw_zinc", "forge:storage_blocks");

    public static class Blocks extends BlockTagsProvider {
        public Blocks(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper files) {
            super(output, registries, ImmersiveMunitions.MODID, files);
        }

        @Override
        protected void addTags(HolderLookup.Provider registries) {
            Block ore = ModBlocks.ZINC_ORE.get(), deepslate = ModBlocks.DEEPSLATE_ZINC_ORE.get();
            tag(block("forge:ores/zinc")).add(ore, deepslate);
            tag(block("forge:ores")).addTag(block("forge:ores/zinc"));
            tag(block("forge:ores_in_ground/stone")).add(ore);
            tag(block("forge:ores_in_ground/deepslate")).add(deepslate);
            tag(block("forge:ore_rates/singular")).add(ore, deepslate);
            tag(block("forge:storage_blocks/zinc")).add(ModBlocks.ZINC_BLOCK.get());
            tag(block("forge:storage_blocks/brass")).add(ModBlocks.BRASS_BLOCK.get());
            tag(block("forge:storage_blocks/raw_zinc")).add(ModBlocks.RAW_ZINC_BLOCK.get());
            tag(block("forge:storage_blocks")).addTags(block("forge:storage_blocks/zinc"), block("forge:storage_blocks/brass"), block("forge:storage_blocks/raw_zinc"));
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
            tag(item("forge:ingots/zinc")).add(ModItems.ZINC_INGOT.get());
            tag(item("forge:ingots/brass")).add(ModItems.BRASS_INGOT.get());
            tag(item("forge:ingots")).addTags(item("forge:ingots/zinc"), item("forge:ingots/brass"));
            tag(item("forge:nuggets/zinc")).add(ModItems.ZINC_NUGGET.get());
            tag(item("forge:nuggets/brass")).add(ModItems.BRASS_NUGGET.get());
            tag(item("forge:nuggets")).addTags(item("forge:nuggets/zinc"), item("forge:nuggets/brass"));
            tag(item("forge:dusts/zinc")).add(ModItems.ZINC_DUST.get());
            tag(item("forge:dusts")).addTag(item("forge:dusts/zinc"));
            tag(item("forge:raw_materials/zinc")).add(ModItems.RAW_ZINC.get());
            tag(item("forge:raw_materials")).addTag(item("forge:raw_materials/zinc"));
            tag(item("forge:plates/brass")).add(ModItems.BRASS_PLATE.get());
            tag(item("forge:plates")).addTag(item("forge:plates/brass"));

            // every projectile, Zero Contact's variants included
            var projectiles = tag(item(ImmersiveMunitions.MODID + ":projectiles"));
            AmmoComponentItems.PROJECTILES.values().forEach(p -> projectiles.add(p.get()));
            AmmoComponentItems.ZERO_CONTACT_PROJECTILES.values().forEach(p -> projectiles.add(p.get()));
        }
    }

    private ModTagProviders() {}
}
