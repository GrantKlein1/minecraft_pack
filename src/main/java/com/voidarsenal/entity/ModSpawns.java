package com.voidarsenal.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.resources.Identifier;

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

		TagKey<Biome> mountains = TagKey.create(Registries.BIOME, Identifier.parse("minecraft:is_mountain"));
		SpawnPlacements.register(
			ModEntityTypes.HALO_SENTINEL,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			(type, level, spawnType, pos, random) -> haloSentinelMaySpawn(level, pos, random)
		);
		BiomeModifications.addSpawn(
			BiomeSelectors.tag(mountains),
			net.minecraft.world.entity.MobCategory.MONSTER,
			ModEntityTypes.HALO_SENTINEL,
			4,
			1,
			2
		);
	}

	private static boolean haloSentinelMaySpawn(
		ServerLevelAccessor level,
		net.minecraft.core.BlockPos pos,
		net.minecraft.util.RandomSource random
	) {
		long dayTime = level.getLevel().getOverworldClockTime();
		if (dayTime >= 13000L) {
			return false;
		}
		if (pos.getY() < 120) {
			return false;
		}
		if (!level.canSeeSky(pos.above())) {
			return false;
		}
		return Monster.checkMonsterSpawnRules(
			ModEntityTypes.HALO_SENTINEL,
			level,
			net.minecraft.world.entity.EntitySpawnReason.NATURAL,
			pos,
			random
		);
	}
}