package com.voidarsenal.worldgen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.block.ModBlocks;

import java.util.List;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.levelgen.GenerationStep;

public final class ModWorldGen {
	public static final ResourceKey<ConfiguredFeature<?, ?>> DAWNSTONE_ORE_CONFIGURED = configuredFeature("dawnstone_ore");
	public static final ResourceKey<PlacedFeature> DAWNSTONE_ORE_PLACED = placedFeature("dawnstone_ore");

	private ModWorldGen() {
	}

	public static void register() {
		registerOreFeatures();

		BiomeModifications.addFeature(
			BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN),
			GenerationStep.Decoration.UNDERGROUND_ORES,
			DAWNSTONE_ORE_PLACED
		);
	}

	private static void registerOreFeatures() {
		OreConfiguration oreConfig = new OreConfiguration(
			List.of(
				OreConfiguration.target(
					new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES),
					ModBlocks.DAWNSTONE_ORE.defaultBlockState()
				)
			),
			6
		);
		ConfiguredFeature<?, ?> configured = new ConfiguredFeature<>(Feature.ORE, oreConfig);
		Registry.register(BuiltInRegistries.CONFIGURED_FEATURE, DAWNSTONE_ORE_CONFIGURED.location(), configured);

		Holder<ConfiguredFeature<?, ?>> configuredHolder = BuiltInRegistries.CONFIGURED_FEATURE
			.getHolderOrThrow(DAWNSTONE_ORE_CONFIGURED);

		PlacedFeature placed = new PlacedFeature(
			configuredHolder,
			List.of(
				CountPlacement.of(6),
				InSquarePlacement.spread(),
				HeightRangePlacement.trapezoid(VerticalAnchor.absolute(144), VerticalAnchor.absolute(256)),
				BiomeFilter.biome()
			)
		);
		Registry.register(BuiltInRegistries.PLACED_FEATURE, DAWNSTONE_ORE_PLACED.location(), placed);
	}

	private static ResourceKey<ConfiguredFeature<?, ?>> configuredFeature(String path) {
		return ResourceKey.create(
			Registries.CONFIGURED_FEATURE,
			Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path)
		);
	}

	private static ResourceKey<PlacedFeature> placedFeature(String path) {
		return ResourceKey.create(
			Registries.PLACED_FEATURE,
			Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path)
		);
	}
}