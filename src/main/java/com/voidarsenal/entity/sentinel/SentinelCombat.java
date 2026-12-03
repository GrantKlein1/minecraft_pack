package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

public final class SentinelCombat {
	private SentinelCombat() {
	}

	public static void tick(HaloSentinelEntity sentinel) {
		if (!sentinel.level().isClientSide() && !sentinel.canFightNow()) {
			sentinel.setTarget(null);
			sentinel.setBeamCasting(false);
		}
		if (sentinel.getBeamCooldown() > 0) {
			sentinel.setBeamCooldown(sentinel.getBeamCooldown() - 1);
		}
	}
}