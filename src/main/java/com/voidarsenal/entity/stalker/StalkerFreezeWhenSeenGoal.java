package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

public class StalkerFreezeWhenSeenGoal extends Goal {
	private final HollowStalkerEntity stalker;

	public StalkerFreezeWhenSeenGoal(HollowStalkerEntity stalker) {
		this.stalker = stalker;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (HollowStalkerEntity.isForceCombatForTestsActive()) {
			return false;
		}
		LivingEntity target = this.stalker.getTarget();
		if (!(target instanceof Player player)) {
			return false;
		}
		return StalkerPlayerLook.isPlayerLookingAt(this.stalker, player);
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		StalkerSynchedData.setFrozenByLook(this.stalker, true);
		this.stalker.getNavigation().stop();
	}

	@Override
	public void stop() {
		StalkerSynchedData.setFrozenByLook(this.stalker, false);
	}

	@Override
	public void tick() {
		this.stalker.getNavigation().stop();
		this.stalker.setDeltaMovement(this.stalker.getDeltaMovement().multiply(0.1D, 1.0D, 0.1D));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}