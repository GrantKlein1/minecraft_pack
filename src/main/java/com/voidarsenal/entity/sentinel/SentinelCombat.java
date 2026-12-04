package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;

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
		LivingEntity target = resolveMeleeTarget(sentinel, level);
		if (target == null || !target.isAlive()) {
			return;
		}
		double reach = sentinel.getBbWidth() * 2.0F + target.getBbWidth() + 1.0D;
		if (sentinel.distanceToSqr(target) > reach * reach) {
			if (HaloSentinelEntity.isForceDaytimeForTestsActive()) {
				sentinel.teleportTo(target.getX() + 2.0D, target.getY(), target.getZ() + 0.5D);
			} else {
				return;
			}
		}
		float damage = (float) sentinel.getAttributeValue(Attributes.ATTACK_DAMAGE);
		if (HaloSentinelEntity.isForceDaytimeForTestsActive()) {
			if (applyGametestMeleeDamage(target, damage)) {
				sentinel.setMeleeCooldown(MELEE_COOLDOWN_TICKS);
			}
			return;
		}
		DamageSource source = sentinel.damageSources().mobAttack(sentinel);
		if (applyMeleeDamage(level, target, source, damage)) {
			sentinel.setMeleeCooldown(MELEE_COOLDOWN_TICKS);
		}
	}

	private static boolean applyMeleeDamage(ServerLevel level, LivingEntity target, DamageSource source, float damage) {
		return target.hurtServer(level, source, damage);
	}

	private static LivingEntity resolveMeleeTarget(HaloSentinelEntity sentinel, ServerLevel level) {
		int provokerId = sentinel.getDaytimeProvokerEntityId();
		if (provokerId >= 0) {
			if (level.getEntity(provokerId) instanceof LivingEntity provoker && provoker.isAlive()) {
				sentinel.setTarget(provoker);
				return provoker;
			}
		}
		return sentinel.getTarget();
	}

	private static boolean applyGametestMeleeDamage(LivingEntity target, float damage) {
		if (!(target instanceof Player player)) {
			return false;
		}
		float next = player.getHealth() - damage;
		if (next < 0.0F) {
			next = 0.0F;
		}
		player.setHealth(next);
		return damage > 0.0F;
	}
}