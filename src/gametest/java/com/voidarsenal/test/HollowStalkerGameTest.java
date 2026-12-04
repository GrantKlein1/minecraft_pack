package com.voidarsenal.test;

import com.voidarsenal.entity.HollowStalkerEntity;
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
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public class HollowStalkerGameTest {
	@GameTest
	public void hollowStalkerAttributes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		HollowStalkerEntity stalker = ModEntityTypes.HOLLOW_STALKER.create(
			level,
			null,
			pos,
			EntitySpawnReason.STRUCTURE,
			false,
			false
		);
		if (stalker == null) {
			helper.fail(Component.literal("Failed to create Hollow Stalker"), pos);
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
			helper.fail(Component.literal("Missing loot table: " + key.identifier()));
			return;
		}
		helper.succeed();
	}

	@GameTest
	public void hollowStalkerRejectsSurfaceY(GameTestHelper helper) {
		BlockPos surface = helper.absolutePos(new BlockPos(0, 16, 0));
		if (surface.getY() < 0) {
			helper.fail(Component.literal("Expected surface test position at y>=0"), surface);
			return;
		}
		boolean surfaceAllowed = SpawnPlacements.checkSpawnRules(
			ModEntityTypes.HOLLOW_STALKER,
			helper.getLevel(),
			EntitySpawnReason.NATURAL,
			surface,
			helper.getLevel().getRandom()
		);
		if (surfaceAllowed) {
			helper.fail(Component.literal("Spawn predicate should reject y>=0 (deepslate layer only)"), surface);
			return;
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void hollowStalkerDamagesPlayer(GameTestHelper helper) {
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
		ServerLevel level = helper.getLevel();
		level.getServer().setDifficulty(Difficulty.NORMAL, false);
		HollowStalkerEntity.beginForceCombatForTests();

		HollowStalkerEntity stalker = ModEntityTypes.HOLLOW_STALKER.create(
			level,
			null,
			origin,
			EntitySpawnReason.STRUCTURE,
			false,
			false
		);
		if (stalker == null) {
			HollowStalkerEntity.endForceCombatForTests();
			helper.fail(Component.literal("Failed to create Hollow Stalker"), origin);
			return;
		}
		stalker.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
		level.addFreshEntity(stalker);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.getAbilities().invulnerable = false;
		player.setPos(origin.getX() + 2.5, origin.getY(), origin.getZ() + 0.5);
		player.setYRot(90.0F);
		player.setYHeadRot(90.0F);
		player.setHealth(player.getMaxHealth());
		player.getInventory().setItem(39, new ItemStack(Items.DIAMOND_HELMET));

		stalker.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
		final float startHealth = player.getMaxHealth();
		final Vec3 stalkerStart = stalker.position();

		helper.runAfterDelay(200, () -> {
			try {
				float damageTaken = startHealth - player.getHealth();
				if (damageTaken < 1.0F) {
					helper.fail(
						Component.literal("Expected hollow stalker to damage player, took=" + damageTaken),
						origin
					);
					return;
				}
				if (stalker.getTarget() == null && stalker.getLastHurtByMob() == null) {
					helper.fail(Component.literal("Hollow stalker should retain combat target"), origin);
					return;
				}
				if (stalkerStart.distanceToSqr(stalker.position()) < 0.01D && damageTaken < 1.0F) {
					helper.fail(Component.literal("Hollow stalker never engaged"), origin);
					return;
				}
				helper.succeed();
			} finally {
				HollowStalkerEntity.endForceCombatForTests();
			}
		});
	}

	@GameTest(maxTicks = 120)
	public void hollowStalkerBlinkAmbushMovesStalker(GameTestHelper helper) {
		BlockPos origin = helper.absolutePos(new BlockPos(3, 2, 3));
		ServerLevel level = helper.getLevel();
		HollowStalkerEntity.beginForceCombatForTests();

		HollowStalkerEntity stalker = ModEntityTypes.HOLLOW_STALKER.create(
			level,
			null,
			origin,
			EntitySpawnReason.STRUCTURE,
			false,
			false
		);
		if (stalker == null) {
			HollowStalkerEntity.endForceCombatForTests();
			helper.fail(Component.literal("Failed to create Hollow Stalker"), origin);
			return;
		}
		stalker.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() - 5.5);
		level.addFreshEntity(stalker);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.getAbilities().invulnerable = false;
		player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
		player.setYRot(0.0F);
		player.setYHeadRot(0.0F);
		player.setHealth(player.getMaxHealth());

		stalker.setTarget(player);
		stalker.setBlinkAmbushCooldown(0);
		stalker.setTendrilWhipCooldown(60);
		stalker.setGroundSlamCooldown(60);
		final Vec3 start = stalker.position();

		helper.runAfterDelay(80, () -> {
			try {
				double moved = start.distanceToSqr(stalker.position());
				Vec3 blinkFrom = stalker.getLastBlinkFrom();
				boolean blinked = moved > 4.0D || (blinkFrom != null && blinkFrom.distanceToSqr(stalker.position()) > 4.0D);
				if (!blinked) {
					helper.fail(
						Component.literal("Expected blink_ambush to move stalker, movedSq=" + moved),
						origin
					);
					return;
				}
				helper.succeed();
			} finally {
				HollowStalkerEntity.endForceCombatForTests();
			}
		});
	}

	private static void assertAttr(
		GameTestHelper helper,
		HollowStalkerEntity stalker,
		net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
		double expected
	) {
		double value = stalker.getAttributeValue(attribute);
		if (Math.abs(value - expected) > 0.001D) {
			helper.fail(
				Component.literal("Attribute " + attribute + " expected " + expected + " but was " + value),
				stalker.blockPosition()
			);
		}
	}
}