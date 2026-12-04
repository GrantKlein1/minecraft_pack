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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

	@GameTest(maxTicks = 300)
	public void haloSentinelAttacksPlayerRepeatedly(GameTestHelper helper) {
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
		ServerLevel level = helper.getLevel();
		level.getServer().setDifficulty(Difficulty.NORMAL, false);
		HaloSentinelEntity.forceDaytimeForTests = Boolean.TRUE;

		HaloSentinelEntity sentinel = ModEntityTypes.HALO_SENTINEL.create(
			level,
			null,
			origin,
			EntitySpawnReason.STRUCTURE,
			false,
			false
		);
		if (sentinel == null) {
			HaloSentinelEntity.forceDaytimeForTests = null;
			helper.fail(Component.literal("Failed to create Halo Sentinel"), origin);
			return;
		}
		sentinel.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
		level.addFreshEntity(sentinel);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setInvulnerable(false);
		player.getAbilities().invulnerable = false;
		player.onUpdateAbilities();
		final double playerX = origin.getX() + 1.5;
		final double playerZ = origin.getZ() + 0.5;
		player.setPos(playerX, origin.getY(), playerZ);
		player.setHealth(player.getMaxHealth());
		player.getInventory().setItem(39, new ItemStack(Items.DIAMOND_HELMET));

		sentinel.hurtServer(level, level.damageSources().playerAttack(player), 2.0F);
		final float startHealth = player.getHealth();

		for (int tick : new int[] { 60, 120, 180 }) {
			helper.runAfterDelay(tick, () -> {
				player.setPos(playerX, origin.getY(), playerZ);
				sentinel.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
			});
		}

		helper.runAfterDelay(240, () -> {
			try {
				if (!sentinel.canFightNow()) {
					helper.fail(Component.literal("Sentinel should fight during day"), origin);
					return;
				}
				if (!sentinelHasAggroOn(sentinel, player)) {
					helper.fail(Component.literal("Sentinel lost aggro during day"), origin);
					return;
				}
				float damageTaken = startHealth - player.getHealth();
				if (damageTaken < 8.0F) {
					helper.fail(
						Component.literal("Expected sentinel to damage player more than once, took=" + damageTaken),
						origin
					);
					return;
				}
				helper.succeed();
			} finally {
				HaloSentinelEntity.forceDaytimeForTests = null;
			}
		});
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

	private static boolean sentinelHasAggroOn(HaloSentinelEntity sentinel, ServerPlayer player) {
		var provokedId = player.getUUID();
		if (sentinel.getTarget() instanceof Player target && target.getUUID().equals(provokedId)) {
			return true;
		}
		if (sentinel.getLastHurtByMob() instanceof Player last
			&& last.getUUID().equals(provokedId)) {
			return true;
		}
		return false;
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