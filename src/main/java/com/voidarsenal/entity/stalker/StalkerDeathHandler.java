package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.particle.ParticleCounts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;

public final class StalkerDeathHandler {
	private static final int DEATH_ANIM_TICKS = 34;

	private StalkerDeathHandler() {
	}

	public static boolean tryAbsorbFatalDamage(HollowStalkerEntity stalker, float damage, DamageSource source) {
		if (stalker.isDying() || stalker.level().isClientSide()) {
			return false;
		}
		if (stalker.getHealth() > damage) {
			return false;
		}
		stalker.beginDying(source);
		return true;
	}

	public static void tickDeath(HollowStalkerEntity stalker) {
		if (!stalker.isDying()) {
			return;
		}
		int ticks = stalker.getDeathAnimTicks();
		ticks++;
		stalker.setDeathAnimTicks(ticks);
		if (stalker.level() instanceof ServerLevel level) {
			if (ticks == 6 || ticks == 16 || ticks == 26) {
				StalkerNetworkEffects.spawnVoidCrumble(stalker, level, ParticleCounts.scaled(16));
			}
			if (ticks == DEATH_ANIM_TICKS) {
				stalker.finishDying(level);
			}
		}
	}
}