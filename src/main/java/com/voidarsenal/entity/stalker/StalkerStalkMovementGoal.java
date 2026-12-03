package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

public class StalkerStalkMovementGoal extends Goal {
	private static final float STALK_SPEED = 0.9F;

	private final HollowStalkerEntity stalker;

	public StalkerStalkMovementGoal(HollowStalkerEntity stalker) {
		this.stalker = stalker;
		this.setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = this.stalker.getTarget();
		if (!(target instanceof Player player)) {
			return false;
		}
		if (StalkerPlayerLook.isPlayerLookingAt(this.stalker, player)) {
			return false;
		}
		return this.stalker.getSensing().hasLineOfSight(player);
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		this.stalker.getEntityData().set(StalkerSynchedData.CREEPING, true);
	}

	@Override
	public void stop() {
		this.stalker.getEntityData().set(StalkerSynchedData.CREEPING, false);
	}

	@Override
	public void tick() {
		LivingEntity target = this.stalker.getTarget();
		if (target == null) {
			return;
		}
		boolean lowLight = this.stalker.level().getMaxLocalRawBrightness(this.stalker.blockPosition()) < 9;
		this.stalker.getEntityData().set(StalkerSynchedData.CREEPING, lowLight || target.isCrouching());
		this.stalker.getNavigation().moveTo(target, STALK_SPEED);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}