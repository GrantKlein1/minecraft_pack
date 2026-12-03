package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.particle.ParticleCounts;

import net.minecraft.server.level.ServerLevel;

public final class StalkerLowLightAmbience {
	private StalkerLowLightAmbience() {
	}

	public static void tick(HollowStalkerEntity stalker) {
		if (!(stalker.level() instanceof ServerLevel level) || level.getGameTime() % 4L != 0L) {
			return;
		}
		int light = level.getMaxLocalRawBrightness(stalker.blockPosition());
		if (light >= 9 || !StalkerSynchedData.isCreeping(stalker)) {
			return;
		}
		level.sendParticles(
			ModParticles.VOID_MOTE,
			stalker.getX(),
			stalker.getY() + stalker.getBbHeight() * 0.65D,
			stalker.getZ(),
			ParticleCounts.scaled(1),
			stalker.getBbWidth() * 0.2D,
			stalker.getBbHeight() * 0.1D,
			stalker.getBbWidth() * 0.2D,
			0.01D
		);
	}
}