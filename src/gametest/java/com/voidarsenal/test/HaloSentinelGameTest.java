package com.voidarsenal.test;

import com.voidarsenal.entity.HaloSentinelEntity;
import com.voidarsenal.entity.ModEntityTypeIds;
import com.voidarsenal.entity.ModEntityTypes;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.loot.LootTable;

public class HaloSentinelGameTest {
	@GameTest
	public void haloSentinelAttributes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		HaloSentinelEntity sentinel = ModEntityTypes.HALO_SENTINEL.create(
			level,
			null,
			pos,
			EntitySpawnReason.STRUCTURE,
			false,
			false
		);
		if (sentinel == null) {
			helper.fail(Component.literal("Failed to create Halo Sentinel"), pos);
			return;
		}
		sentinel.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		level.addFreshEntity(sentinel);

		assertAttr(helper, sentinel, Attributes.MAX_HEALTH, 30.0D);
		assertAttr(helper, sentinel, Attributes.ATTACK_DAMAGE, 5.0D);
		assertAttr(helper, sentinel, Attributes.ARMOR, 4.0D);
		assertAttr(helper, sentinel, Attributes.MOVEMENT_SPEED, 0.27D);
		assertAttr(helper, sentinel, Attributes.FOLLOW_RANGE, 24.0D);
		assertAttr(helper, sentinel, Attributes.KNOCKBACK_RESISTANCE, 0.1D);
		helper.succeed();
	}

	@GameTest
	public void haloSentinelLootTableExists(GameTestHelper helper) {
		ResourceKey<LootTable> key = ModEntityTypeIds.HALO_SENTINEL_LOOT;
		if (helper.getLevel().getServer().reloadableRegistries().getLootTable(key) == LootTable.EMPTY) {
			helper.fail(Component.literal("Missing loot table: " + key.identifier()));
			return;
		}
		helper.succeed();
	}

	@GameTest
	public void haloSentinelRejectsLowAltitude(GameTestHelper helper) {
		BlockPos low = helper.absolutePos(new BlockPos(0, 64, 0));
		boolean allowed = SpawnPlacements.checkSpawnRules(
			ModEntityTypes.HALO_SENTINEL,
			helper.getLevel(),
			EntitySpawnReason.NATURAL,
			low,
			helper.getLevel().getRandom()
		);
		if (allowed) {
			helper.fail(Component.literal("Spawn predicate should reject y < 120"), low);
			return;
		}
		helper.succeed();
	}

	private static void assertAttr(
		GameTestHelper helper,
		HaloSentinelEntity sentinel,
		net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
		double expected
	) {
		double value = sentinel.getAttributeValue(attribute);
		if (Math.abs(value - expected) > 0.001D) {
			helper.fail(
				Component.literal("Attribute " + attribute + " expected " + expected + " but was " + value),
				sentinel.blockPosition()
			);
		}
	}
}