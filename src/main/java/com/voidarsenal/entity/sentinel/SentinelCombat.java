package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
		if (sentinel.level() instanceof ServerLevel level) {
			int provokerId = sentinel.getDaytimeProvokerEntityId();
			if (provokerId >= 0 && level.getEntity(provokerId) instanceof Player provoker && provoker.isAlive()) {
				sentinel.setTarget(provoker);
			}
			LivingEntity target = sentinel.getTarget();
			if (target != null && sentinel.getAttackStrengthScale(0.0F) >= 1.0F) {
				double reach = sentinel.getBbWidth() * 2.0F + target.getBbWidth() + 1.0D;
				if (sentinel.distanceToSqr(target) <= reach * reach) {
					float damage = (float) sentinel.getAttributeValue(Attributes.ATTACK_DAMAGE);
					if (target.hurtServer(level, level.damageSources().mobAttack(sentinel), damage)) {
						sentinel.playAttackSound();
					}
					sentinel.resetAttackStrengthTicker();
				}
			}
		}
		if (sentinel.getBeamCooldown() > 0) {
			sentinel.setBeamCooldown(sentinel.getBeamCooldown() - 1);
		}
	}
}