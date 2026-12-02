package com.voidarsenal.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModSpawns {
	private ModSpawns() {
	}

	public static void register() {
		SpawnPlacements.register(
			ModEntityTypes.HOLLOW_STALKER,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			(type, level, spawnType, pos, random) ->
				pos.getY() < 0
					&& Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random)
		);

		BiomeModifications.addSpawn(
			BiomeSelectors.foundInOverworld(),
			net.minecraft.world.entity.MobCategory.MONSTER,
			ModEntityTypes.HOLLOW_STALKER,
			15,
			1,
			1
		);
	}
}