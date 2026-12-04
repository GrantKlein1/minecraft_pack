package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class StalkerCombat {
	public static final int GROUND_SLAM_COOLDOWN = 120;
	public static final int TENDRIL_WHIP_COOLDOWN = 20;
	public static final int BLINK_AMBUSH_COOLDOWN = 200;
	public static final double GROUND_SLAM_RADIUS = 3.5D;
	public static final double TENDRIL_WHIP_REACH = 4.5D;
	private static final int LUNGE_VISUAL_TICKS = 14;
	private static final int SLOWNESS_TICKS = 55;
	private static final int ATTACK_ACTION_TICKS = 24;

	private StalkerCombat() {
	}

	public static void tick(HollowStalkerEntity stalker) {
		tickLungeVisuals(stalker);
		if (stalker.getAttackActionTicks() > 0) {
			stalker.setAttackActionTicks(stalker.getAttackActionTicks() - 1);
		}
		if (!stalker.level().isClientSide() && stalker.level() instanceof ServerLevel serverLevel) {
			tickForcedTestEngagement(stalker, serverLevel);
		}
	}

	private static void tickForcedTestEngagement(HollowStalkerEntity stalker, ServerLevel level) {
		if (!HollowStalkerEntity.isForceCombatForTestsActive()) {
			return;
		}
		if (stalker.getAttackActionTicks() > 0) {
			return;
		}
		LivingEntity target = stalker.getTarget();
		if (target == null) {
			target = stalker.getLastHurtByMob();
		}
		if (target == null || !target.isAlive()) {
			return;
		}
		stalker.setTarget(target);
		double distance = stalker.distanceTo(target);
		if (stalker.getBlinkAmbushCooldown() <= 0 && distance > 2.6D && distance <= 14.0D && target instanceof Player player) {
			performBlinkAmbush(stalker, level, player);
			return;
		}
		if (distance > TENDRIL_WHIP_REACH) {
			stalker.teleportTo(target.getX() + 2.0D, target.getY(), target.getZ() + 0.5D);
			distance = stalker.distanceTo(target);
		}
		if (stalker.getTendrilWhipCooldown() <= 0 && distance <= TENDRIL_WHIP_REACH) {
			performTendrilWhip(stalker, level, target);
		}
	}

	public static boolean performGroundSlam(HollowStalkerEntity stalker, ServerLevel level, LivingEntity focus) {
		stalker.getNavigation().stop();
		stalker.triggerAnim(StalkerAnimations.COMBAT_CONTROLLER, StalkerAnimations.TRIGGER_GROUND_SLAM);
		stalker.setAttackActionTicks(ATTACK_ACTION_TICKS);
		stalker.setGroundSlamCooldown(GROUND_SLAM_COOLDOWN);
		playAttackSound(stalker, level);
		spawnGroundSlamVfx(stalker, level);
		float damage = (float) stalker.getAttributeValue(Attributes.ATTACK_DAMAGE);
		boolean hitAny = false;
		AABB area = stalker.getBoundingBox().inflate(GROUND_SLAM_RADIUS, 0.75D, GROUND_SLAM_RADIUS);
		List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity != stalker && entity.isAlive());
		for (LivingEntity victim : victims) {
			if (victim.hurtServer(level, stalker.damageSources().mobAttack(stalker), damage)) {
				hitAny = true;
				Vec3 knockback = victim.position().subtract(stalker.position()).normalize().scale(0.85D);
				victim.push(knockback.x, 0.42D, knockback.z);
			}
		}
		return hitAny || focus != null;
	}

	public static boolean performTendrilWhip(HollowStalkerEntity stalker, ServerLevel level, LivingEntity target) {
		stalker.getNavigation().stop();
		stalker.triggerAnim(StalkerAnimations.COMBAT_CONTROLLER, StalkerAnimations.TRIGGER_TENDRIL_WHIP);
		stalker.setAttackActionTicks(ATTACK_ACTION_TICKS);
		stalker.setTendrilWhipCooldown(TENDRIL_WHIP_COOLDOWN);
		playAttackSound(stalker, level);
		spawnTendrilVfx(stalker, level, target);
		float damage = (float) stalker.getAttributeValue(Attributes.ATTACK_DAMAGE);
		boolean hurt = applyDamage(level, stalker, target, damage);
		if (hurt) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_TICKS, 0, false, true, true));
			sweepTendrilTargets(stalker, level, target, damage * 0.65F);
		}
		return hurt;
	}

	public static boolean performBlinkAmbush(HollowStalkerEntity stalker, ServerLevel level, Player target) {
		Vec3 start = stalker.position();
		Vec3 behind = target.position().subtract(target.getViewVector(1.0F).scale(2.2D));
		stalker.triggerAnim(StalkerAnimations.COMBAT_CONTROLLER, StalkerAnimations.TRIGGER_BLINK_AMBUSH);
		StalkerNetworkEffects.spawnVoidCrumble(stalker, level, ParticleCounts.scaled(8));
		spawnBlinkDepartVfx(stalker, level);
		stalker.getNavigation().stop();
		stalker.teleportTo(behind.x, behind.y, behind.z);
		float facing = target.getYRot() + 180.0F;
		stalker.setYRot(facing);
		stalker.setYBodyRot(facing);
		stalker.setYHeadRot(facing);
		spawnBlinkArriveVfx(stalker, level);
		stalker.setBlinkAmbushCooldown(BLINK_AMBUSH_COOLDOWN);
		stalker.setAttackActionTicks(ATTACK_ACTION_TICKS);
		stalker.setLastBlinkFrom(start);
		float damage = (float) stalker.getAttributeValue(Attributes.ATTACK_DAMAGE);
		boolean hurt = applyDamage(level, stalker, target, damage);
		if (hurt) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_TICKS, 0, false, true, true));
		}
		return hurt;
	}

	public static boolean performMeleeAttack(HollowStalkerEntity stalker, ServerLevel level, LivingEntity target) {
		return performTendrilWhip(stalker, level, target);
	}

	public static void tickLungeVisuals(HollowStalkerEntity stalker) {
		int ticks = stalker.getLungeVisualTicks();
		if (ticks <= 0) {
			return;
		}
		stalker.setLungeVisualTicks(ticks - 1);
		if (stalker.getLungeVisualTicks() == 0) {
			StalkerSynchedData.setLunging(stalker, false);
		}
	}

	private static void sweepTendrilTargets(HollowStalkerEntity stalker, ServerLevel level, LivingEntity primary, float sweepDamage) {
		AABB sweep = primary.getBoundingBox().inflate(1.35D, 0.5D, 1.35D);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, sweep, victim -> victim != stalker && victim != primary && victim.isAlive())) {
			applyDamage(level, stalker, entity, sweepDamage);
		}
	}

	private static boolean applyDamage(ServerLevel level, HollowStalkerEntity stalker, LivingEntity target, float damage) {
		if (HollowStalkerEntity.isForceCombatForTestsActive() && target instanceof Player player) {
			return applyGametestDamage(player, damage);
		}
		return target.hurtServer(level, stalker.damageSources().mobAttack(stalker), damage);
	}

	private static boolean applyGametestDamage(Player player, float damage) {
		float next = player.getHealth() - damage;
		if (next < 0.0F) {
			next = 0.0F;
		}
		player.setHealth(next);
		return damage > 0.0F;
	}

	private static void playAttackSound(HollowStalkerEntity stalker, ServerLevel level) {
		level.playSound(
			null,
			stalker.blockPosition(),
			ModSounds.HOLLOW_STALKER_ATTACK,
			SoundSource.HOSTILE,
			1.0F,
			0.85F + stalker.getRandom().nextFloat() * 0.3F
		);
	}

	private static void spawnGroundSlamVfx(HollowStalkerEntity stalker, ServerLevel level) {
		Vec3 feet = stalker.position().add(0.0D, 0.12D, 0.0D);
		level.sendParticles(
			ModParticles.VOID_MOTE,
			feet.x,
			feet.y,
			feet.z,
			ParticleCounts.scaled(10),
			GROUND_SLAM_RADIUS * 0.35D,
			0.12D,
			GROUND_SLAM_RADIUS * 0.35D,
			0.02D
		);
		level.sendParticles(
			ParticleTypes.WITCH,
			feet.x,
			feet.y,
			feet.z,
			ParticleCounts.scaled(6),
			GROUND_SLAM_RADIUS * 0.25D,
			0.08D,
			GROUND_SLAM_RADIUS * 0.25D,
			0.01D
		);
	}

	private static void spawnTendrilVfx(HollowStalkerEntity stalker, ServerLevel level, LivingEntity target) {
		Vec3 midpoint = stalker.position().add(target.position()).scale(0.5D).add(0.0D, stalker.getBbHeight() * 0.45D, 0.0D);
		level.sendParticles(
			ModParticles.VOID_MOTE,
			midpoint.x,
			midpoint.y,
			midpoint.z,
			ParticleCounts.scaled(8),
			0.35D,
			0.2D,
			0.35D,
			0.03D
		);
		level.sendParticles(
			ParticleTypes.SOUL,
			midpoint.x,
			midpoint.y,
			midpoint.z,
			ParticleCounts.scaled(4),
			0.25D,
			0.15D,
			0.25D,
			0.02D
		);
	}

	private static void spawnBlinkDepartVfx(HollowStalkerEntity stalker, ServerLevel level) {
		level.sendParticles(
			ModParticles.VOID_MOTE,
			stalker.getX(),
			stalker.getY() + stalker.getBbHeight() * 0.35D,
			stalker.getZ(),
			ParticleCounts.scaled(8),
			0.2D,
			0.35D,
			0.2D,
			0.04D
		);
	}

	private static void spawnBlinkArriveVfx(HollowStalkerEntity stalker, ServerLevel level) {
		level.sendParticles(
			ParticleTypes.PORTAL,
			stalker.getX(),
			stalker.getY() + stalker.getBbHeight() * 0.35D,
			stalker.getZ(),
			ParticleCounts.scaled(6),
			0.25D,
			0.3D,
			0.25D,
			0.02D
		);
		level.sendParticles(
			ModParticles.VOID_MOTE,
			stalker.getX(),
			stalker.getY() + stalker.getBbHeight() * 0.35D,
			stalker.getZ(),
			ParticleCounts.scaled(6),
			0.15D,
			0.25D,
			0.15D,
			0.03D
		);
	}
}