package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public final class SentinelCombat {
	private SentinelCombat() {
	}

	public static void tick(HaloSentinelEntity sentinel) {
		if (sentinel.level().isClientSide()) {
			return;
		}
		if (!sentinel.canFightNow()) {
			sentinel.clearDaytimeProvoker();
			sentinel.setTarget(null);
			sentinel.setBeamCasting(false);
			return;
		}
		if (sentinel.getTarget() == null && sentinel.level() instanceof ServerLevel level) {
			int provokerId = sentinel.getDaytimeProvokerEntityId();
			if (provokerId >= 0 && level.getEntity(provokerId) instanceof Player provoker && provoker.isAlive()) {
				sentinel.setTarget(provoker);
			}
		}
		if (sentinel.getBeamCooldown() > 0) {
			sentinel.setBeamCooldown(sentinel.getBeamCooldown() - 1);
		}
	}
}