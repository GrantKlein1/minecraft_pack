package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;
import com.voidarsenal.particle.ParticleCounts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class SentinelBeamAttackGoal extends Goal {
	public static final int WINDUP_TICKS = 20;
	public static final int CAST_TICKS = 12;
	public static final int COOLDOWN_TICKS = 60;
	public static final double MIN_RANGE = 4.0D;
	public static final double MAX_RANGE = 16.0D;
	public static final float BEAM_DAMAGE = 6.0F;

	private final HaloSentinelEntity sentinel;
	private int phaseTicks;
	private int phase;

	public SentinelBeamAttackGoal(HaloSentinelEntity sentinel) {
		this.sentinel = sentinel;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!this.sentinel.canFightNow()) {
			return false;
		}
		if (this.sentinel.getBeamCooldown() > 0) {
			return false;
		}
		LivingEntity target = this.sentinel.getTarget();
		if (target == null || !target.isAlive()) {
			return false;
		}
		double dist = this.sentinel.distanceToSqr(target);
		return dist >= MIN_RANGE * MIN_RANGE && dist <= MAX_RANGE * MAX_RANGE;
	}

	@Override
	public boolean canContinueToUse() {
		return this.phase > 0 && this.sentinel.canFightNow() && this.sentinel.getTarget() != null;
	}

	@Override
	public void start() {
		this.sentinel.getNavigation().stop();
		this.phase = 1;
		this.phaseTicks = 0;
		this.sentinel.setBeamCasting(true);
	}

	@Override
	public void stop() {
		this.phase = 0;
		this.phaseTicks = 0;
		this.sentinel.setBeamCasting(false);
	}

	@Override
	public void tick() {
		LivingEntity target = this.sentinel.getTarget();
		if (target == null) {
			this.stop();
			return;
		}
		this.sentinel.getLookControl().setLookAt(target, 30.0F, 30.0F);
		this.phaseTicks++;
		if (this.phase == 1) {
			spawnWindupParticles();
			if (this.phaseTicks >= WINDUP_TICKS) {
				this.phase = 2;
				this.phaseTicks = 0;
				fireBeam(target);
			}
		} else if (this.phaseTicks >= CAST_TICKS) {
			this.sentinel.setBeamCooldown(COOLDOWN_TICKS);
			this.stop();
		}
	}

	private void spawnWindupParticles() {
		if (!(this.sentinel.level() instanceof ServerLevel level)) {
			return;
		}
		double x = this.sentinel.getX();
		double y = this.sentinel.getY() + 1.6D;
		double z = this.sentinel.getZ();
		if (this.phaseTicks % 4 == 0) {
			level.sendParticles(ParticleTypes.GLOW, x, y, z, ParticleCounts.scaled(4), 0.25D, 0.2D, 0.25D, 0.01D);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, ParticleCounts.scaled(3), 0.2D, 0.15D, 0.2D, 0.02D);
		}
	}

	private void fireBeam(LivingEntity target) {
		if (!(this.sentinel.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 from = this.sentinel.getEyePosition();
		Vec3 to = target.getEyePosition();
		Vec3 step = to.subtract(from).scale(0.2D);
		for (int i = 0; i < ParticleCounts.scaledLoopIterations(18); i++) {
			Vec3 p = from.add(step.scale(i));
			level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		if (this.sentinel.hasLineOfSight(target)) {
			target.hurtServer(level, level.damageSources().mobAttack(this.sentinel), BEAM_DAMAGE);
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
		}
	}
}