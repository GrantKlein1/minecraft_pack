package com.voidarsenal.worldgen;

import com.voidarsenal.VoidArsenalMod;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class ModWorldGen {
	public static final ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> DAWNSTONE_ORE_PLACED = placedFeature("dawnstone_ore");

	private ModWorldGen() {
	}

	public static void register() {
		// Mirror of conceptual void ore (deep overworld) but at mountain-peak altitude.
		BiomeModifications.addFeature(
			BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN),
			GenerationStep.Decoration.UNDERGROUND_ORES,
			DAWNSTONE_ORE_PLACED
		);
	}

	private static ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> placedFeature(String path) {
		return ResourceKey.create(
			Registries.PLACED_FEATURE,
			Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path)
		);
	}
}