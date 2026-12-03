package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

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
}