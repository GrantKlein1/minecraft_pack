package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

public class StalkerAttackGoal extends Goal {
	private final HollowStalkerEntity stalker;

	public StalkerAttackGoal(HollowStalkerEntity stalker) {
		this.stalker = stalker;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = this.stalker.getTarget();
		if (target == null || !target.isAlive()) {
			return false;
		}
		if (!HollowStalkerEntity.isForceCombatForTestsActive()
			&& target instanceof Player player
			&& StalkerPlayerLook.isPlayerLookingAt(this.stalker, player)) {
			return false;
		}
		if (this.stalker.getAttackActionTicks() > 0) {
			return true;
		}
		return this.stalker.distanceToSqr(target) <= 400.0D;
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void tick() {
		tickCooldowns();
		LivingEntity target = this.stalker.getTarget();
		if (target == null) {
			return;
		}
		this.stalker.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (this.stalker.getAttackActionTicks() > 0) {
			this.stalker.getNavigation().stop();
			return;
		}
		if (!(this.stalker.level() instanceof ServerLevel level)) {
			return;
		}

		double distance = this.stalker.distanceTo(target);
		if (tryBlinkAmbush(level, target, distance)) {
			return;
		}
		if (tryGroundSlam(level, target, distance)) {
			return;
		}
		if (tryTendrilWhip(level, target, distance)) {
			return;
		}
		this.stalker.getNavigation().moveTo(target, 1.15D);
	}

	private boolean tryBlinkAmbush(ServerLevel level, LivingEntity target, double distance) {
		if (this.stalker.getBlinkAmbushCooldown() > 0) {
			return false;
		}
		if (!(target instanceof Player player)) {
			return false;
		}
		if (!HollowStalkerEntity.isForceCombatForTestsActive() && StalkerPlayerLook.isPlayerLookingAt(this.stalker, player)) {
			return false;
		}
		if (!this.stalker.getSensing().hasLineOfSight(player) && !HollowStalkerEntity.isForceCombatForTestsActive()) {
			return false;
		}
		if (distance <= 2.6D || distance > 14.0D) {
			return false;
		}
		StalkerCombat.performBlinkAmbush(this.stalker, level, player);
		return true;
	}

	private boolean tryGroundSlam(ServerLevel level, LivingEntity target, double distance) {
		if (this.stalker.getGroundSlamCooldown() > 0) {
			return false;
		}
		if (distance > StalkerCombat.GROUND_SLAM_RADIUS + 0.35D) {
			return false;
		}
		this.stalker.getNavigation().moveTo(target, 1.0D);
		if (distance > StalkerCombat.GROUND_SLAM_RADIUS) {
			return false;
		}
		StalkerCombat.performGroundSlam(this.stalker, level, target);
		return true;
	}

	private boolean tryTendrilWhip(ServerLevel level, LivingEntity target, double distance) {
		if (this.stalker.getTendrilWhipCooldown() > 0) {
			return false;
		}
		if (distance > StalkerCombat.TENDRIL_WHIP_REACH) {
			return false;
		}
		StalkerCombat.performTendrilWhip(this.stalker, level, target);
		return true;
	}

	private void tickCooldowns() {
		if (this.stalker.getGroundSlamCooldown() > 0) {
			this.stalker.setGroundSlamCooldown(this.stalker.getGroundSlamCooldown() - 1);
		}
		if (this.stalker.getTendrilWhipCooldown() > 0) {
			this.stalker.setTendrilWhipCooldown(this.stalker.getTendrilWhipCooldown() - 1);
		}
		if (this.stalker.getBlinkAmbushCooldown() > 0) {
			this.stalker.setBlinkAmbushCooldown(this.stalker.getBlinkAmbushCooldown() - 1);
		}
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}