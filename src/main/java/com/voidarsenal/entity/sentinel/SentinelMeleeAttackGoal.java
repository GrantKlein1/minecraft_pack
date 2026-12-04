package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class SentinelMeleeAttackGoal extends MeleeAttackGoal {
	private final HaloSentinelEntity sentinel;

	public SentinelMeleeAttackGoal(HaloSentinelEntity sentinel, double speed, boolean followEvenIfNotSeen) {
		super(sentinel, speed, followEvenIfNotSeen);
		this.sentinel = sentinel;
	}

	@Override
	public boolean canUse() {
		return this.sentinel.canFightNow() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return this.sentinel.canFightNow() && super.canContinueToUse();
	}

	@Override
	protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
		if (distToTargetSqr <= this.getAttackReachSqr(target)
			&& this.sentinel.level() instanceof ServerLevel level
			&& this.sentinel.canFightNow()) {
			float damage = (float) this.sentinel.getAttributeValue(Attributes.ATTACK_DAMAGE);
			if (target.hurtServer(level, level.damageSources().mobAttack(this.sentinel), damage)) {
				return;
			}
		}
		super.checkAndPerformAttack(target, distToTargetSqr);
	}
}