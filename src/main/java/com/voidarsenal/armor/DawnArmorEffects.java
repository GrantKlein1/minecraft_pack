package com.voidarsenal.armor;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

public final class DawnArmorEffects {
	private static final int SUNLIGHT_REGEN_INTERVAL = 40;
	private static final int SUNHEART_FLASH_COOLDOWN = 20 * 60;
	private static final int SUNHEART_FLASH_BLINDNESS = 5 * 20;
	private static final double FLASH_RADIUS = 8.0;
	private static final float LOW_HP_THRESHOLD = 8.0F;

	private DawnArmorEffects() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tickPlayer(player);
			}
		});
	}

	private static void tickPlayer(ServerPlayer player) {
		DawnArmorSets set = DawnArmorSets.fullSetWorn(player);
		if (set == null) {
			DawnArmorPlayerState.clear(player);
			return;
		}

		if (set == DawnArmorSets.DAWNSTEEL) {
			tickDawnsteel(player);
		} else {
			tickSunheart(player);
		}
	}

	private static void tickDawnsteel(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		if (!isOverworldDaytime(level)) {
			return;
		}
		if (!level.canSeeSky(player.blockPosition())) {
			return;
		}
		long tick = level.getGameTime();
		if (tick % SUNLIGHT_REGEN_INTERVAL != 0) {
			return;
		}
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 0, true, false, true));
	}

	private static void tickSunheart(ServerPlayer player) {
		player.removeEffect(MobEffects.DARKNESS);
		player.removeEffect(MobEffects.BLINDNESS);
		player.removeEffect(MobEffects.WITHER);

		if (player.getHealth() > LOW_HP_THRESHOLD) {
			return;
		}

		ServerLevel level = (ServerLevel) player.level();
		long gameTime = level.getGameTime();
		if (gameTime - DawnArmorPlayerState.lastFlashTick(player) < SUNHEART_FLASH_COOLDOWN) {
			return;
		}

		AABB box = player.getBoundingBox().inflate(FLASH_RADIUS);
		boolean hitHostile = false;
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
			if (entity == player || !(entity instanceof Enemy)) {
				continue;
			}
			entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SUNHEART_FLASH_BLINDNESS, 0), player);
			hitHostile = true;
		}

		if (hitHostile) {
			DawnArmorPlayerState.setLastFlashTick(player, gameTime);
			VoidArmorVfx.broadcastArmorPulse(player, DawnArmorSets.SUNHEART.materialId());
		}
	}

	private static boolean isOverworldDaytime(ServerLevel level) {
		long time = level.getLevelData().getDayTime() % 24000L;
		return time < 13000L || time >= 23000L;
	}
}