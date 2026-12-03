package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

public class StalkerLungeAttackGoal extends Goal {
	private static final double ATTACK_REACH_SQR = 4.25D;
	private static final int ATTACK_COOLDOWN = 18;

	private final HollowStalkerEntity stalker;
	private int attackCooldown;

	public StalkerLungeAttackGoal(HollowStalkerEntity stalker) {
		this.stalker = stalker;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = this.stalker.getTarget();
		if (target == null || !target.isAlive()) {
			return false;
		}
		if (target instanceof Player player && StalkerPlayerLook.isPlayerLookingAt(this.stalker, player)) {
			return false;
		}
		return this.stalker.distanceToSqr(target) <= 256.0D;
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void tick() {
		LivingEntity target = this.stalker.getTarget();
		if (target == null) {
			return;
		}
		this.stalker.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = this.stalker.distanceToSqr(target);
		if (distance > ATTACK_REACH_SQR) {
			this.stalker.getNavigation().moveTo(target, 1.25D);
			return;
		}
		this.stalker.getNavigation().stop();
		if (this.attackCooldown > 0) {
			this.attackCooldown--;
			return;
		}
		this.attackCooldown = ATTACK_COOLDOWN;
		if (this.stalker.level() instanceof ServerLevel serverLevel) {
			StalkerCombat.performMeleeAttack(this.stalker, serverLevel, target);
		}
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}