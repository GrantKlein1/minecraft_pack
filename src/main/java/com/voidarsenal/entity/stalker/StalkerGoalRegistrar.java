package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

public final class StalkerGoalRegistrar {
	private StalkerGoalRegistrar() {
	}

	public static void register(HollowStalkerEntity stalker) {
		stalker.addStalkerGoals(
			new FloatGoal(stalker),
			new StalkerFreezeWhenSeenGoal(stalker),
			new StalkerBlinkGoal(stalker),
			new StalkerLungeAttackGoal(stalker),
			new StalkerStalkMovementGoal(stalker),
			new WaterAvoidingRandomStrollGoal(stalker, 0.8D),
			new LookAtPlayerGoal(stalker, Player.class, 8.0F),
			new RandomLookAroundGoal(stalker)
		);
		stalker.addStalkerTargets(
			new HurtByTargetGoal(stalker),
			new NearestAttackableTargetGoal<>(stalker, Player.class, true)
		);
	}
}