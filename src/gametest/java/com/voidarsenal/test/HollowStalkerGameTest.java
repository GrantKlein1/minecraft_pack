package com.voidarsenal.test;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.entity.ModEntityTypeIds;
import com.voidarsenal.entity.ModEntityTypes;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.server.level.ServerLevel;

public class HollowStalkerGameTest implements FabricGameTest {
	@GameTest
	public void hollowStalkerAttributes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		HollowStalkerEntity stalker = ModEntityTypes.HOLLOW_STALKER.create(level);
		if (stalker == null) {
			helper.fail("Failed to create Hollow Stalker", pos);
			return;
		}
		stalker.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		level.addFreshEntity(stalker);

		assertAttr(helper, stalker, Attributes.MAX_HEALTH, 30.0D);
		assertAttr(helper, stalker, Attributes.ATTACK_DAMAGE, 5.0D);
		assertAttr(helper, stalker, Attributes.ARMOR, 4.0D);
		assertAttr(helper, stalker, Attributes.MOVEMENT_SPEED, 0.27D);
		assertAttr(helper, stalker, Attributes.FOLLOW_RANGE, 24.0D);
		assertAttr(helper, stalker, Attributes.KNOCKBACK_RESISTANCE, 0.1D);

		helper.succeed();
	}

	@GameTest
	public void hollowStalkerLootTableExists(GameTestHelper helper) {
		ResourceKey<LootTable> key = ModEntityTypeIds.HOLLOW_STALKER_LOOT;
		if (helper.getLevel().getServer().reloadableRegistries().getLootTable(key) == LootTable.EMPTY) {
			helper.fail("Missing loot table: " + key.identifier());
			return;
		}
		helper.succeed();
	}

	@GameTest
	public void hollowStalkerRejectsSurfaceY(GameTestHelper helper) {
		BlockPos surface = helper.absolutePos(new BlockPos(0, 16, 0));
		if (surface.getY() < 0) {
			helper.fail("Expected surface test position at y>=0", surface);
			return;
		}
		boolean surfaceAllowed = SpawnPlacements.checkSpawnRules(
			ModEntityTypes.HOLLOW_STALKER,
			helper.getLevel(),
			EntitySpawnReason.NATURAL,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			surface,
			helper.getLevel().getRandom()
		);
		if (surfaceAllowed) {
			helper.fail("Spawn predicate should reject y>=0 (deepslate layer only)", surface);
			return;
		}
		helper.succeed();
	}

	private static void assertAttr(
		GameTestHelper helper,
		HollowStalkerEntity stalker,
		net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
		double expected
	) {
		double value = stalker.getAttributeValue(attribute);
		if (Math.abs(value - expected) > 0.001D) {
			helper.fail("Attribute " + attribute + " expected " + expected + " but was " + value, stalker.blockPosition());
		}
	}
}