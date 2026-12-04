package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class SentinelCombat {
	private static final int MELEE_COOLDOWN_TICKS = 20;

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
			tickMeleeDamage(sentinel, level);
		}
		if (sentinel.getBeamCooldown() > 0) {
			sentinel.setBeamCooldown(sentinel.getBeamCooldown() - 1);
		}
	}

	private static void tickMeleeDamage(HaloSentinelEntity sentinel, ServerLevel level) {
		int cooldown = sentinel.getMeleeCooldown();
		if (cooldown > 0) {
			sentinel.setMeleeCooldown(cooldown - 1);
			return;
		}
		LivingEntity target = sentinel.getTarget();
		if (target == null || !target.isAlive()) {
			return;
		}
		double reach = sentinel.getBbWidth() * 2.0F + target.getBbWidth() + 1.0D;
		if (sentinel.distanceToSqr(target) > reach * reach) {
			return;
		}
		float damage = (float) sentinel.getAttributeValue(Attributes.ATTACK_DAMAGE);
		if (target.hurtServer(level, sentinel.damageSources().mobAttack(sentinel), damage)) {
			sentinel.setMeleeCooldown(MELEE_COOLDOWN_TICKS);
		}
	}
}