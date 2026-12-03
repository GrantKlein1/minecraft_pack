package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

public final class SentinelGoalRegistrar {
	private SentinelGoalRegistrar() {
	}

	public static void register(HaloSentinelEntity sentinel) {
		sentinel.addSentinelGoals(
			0,
			new FloatGoal(sentinel),
			new SentinelBeamAttackGoal(sentinel),
			new SentinelMeleeAttackGoal(sentinel, 1.05D, true),
			new WaterAvoidingRandomStrollGoal(sentinel, 0.75D),
			new LookAtPlayerGoal(sentinel, Player.class, 10.0F),
			new RandomLookAroundGoal(sentinel)
		);
		sentinel.addSentinelTargets(
			new HurtByTargetGoal(sentinel),
			new NearestAttackableTargetGoal<>(sentinel, Player.class, false)
		);
	}
}