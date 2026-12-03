package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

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
			UUID provokerId = sentinel.getDaytimeProvoker();
			if (provokerId != null) {
				Player provoker = level.getPlayerByUUID(provokerId);
				if (provoker != null && provoker.isAlive()) {
					sentinel.setTarget(provoker);
				}
			}
		}
		if (sentinel.getBeamCooldown() > 0) {
			sentinel.setBeamCooldown(sentinel.getBeamCooldown() - 1);
		}
	}
}