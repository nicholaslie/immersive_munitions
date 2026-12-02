package dev.immersive_munitions.datagen;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.registry.ModBlocks;
import dev.immersive_munitions.worldgen.AddFeaturesUnlessModLoaded;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Zinc ore: veins of size 10, 16 a chunk, the same as vanilla copper, from y -64 to 55 (most around the middle) in every Overworld biome. The biome
 * modifier skips it when Immersive Geology or Create, which have their own zinc, is installed (AddFeaturesUnlessModLoaded).
 */
public class ModWorldgen extends DatapackBuiltinEntriesProvider {
    static final ResourceKey<ConfiguredFeature<?, ?>> ZINC_ORE = ResourceKey.create(Registries.CONFIGURED_FEATURE, id("zinc_ore"));
    static final ResourceKey<PlacedFeature> ZINC_ORE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, id("zinc_ore_placed"));
    static final ResourceKey<BiomeModifier> ZINC_ORE_MODIFIER = ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, id("zinc_ore"));

    static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.CONFIGURED_FEATURE, ModWorldgen::configuredFeatures)
            .add(Registries.PLACED_FEATURE, ModWorldgen::placedFeatures)
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ModWorldgen::biomeModifiers);

    public ModWorldgen(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(ImmersiveMunitions.MODID));
    }

    private static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(ZINC_ORE, new ConfiguredFeature<>(Feature.ORE, new OreConfiguration(List.of(
                OreConfiguration.target(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), ModBlocks.ZINC_ORE.get().defaultBlockState()),
                OreConfiguration.target(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), ModBlocks.DEEPSLATE_ZINC_ORE.get().defaultBlockState())),
                10)));
    }

    private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> features = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(ZINC_ORE_PLACED, new PlacedFeature(features.getOrThrow(ZINC_ORE), List.of(
                CountPlacement.of(16), InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.absolute(-64), VerticalAnchor.absolute(55)),
                BiomeFilter.biome())));
    }

    private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
        context.register(ZINC_ORE_MODIFIER, new AddFeaturesUnlessModLoaded(
                context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
                HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(ZINC_ORE_PLACED)),
                GenerationStep.Decoration.UNDERGROUND_ORES, List.of("immersivegeology", "create")));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, path);
    }
}
