package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;

public class StalkerLungeAttackGoal extends MeleeAttackGoal {
	public StalkerLungeAttackGoal(HollowStalkerEntity stalker) {
		super(stalker, 1.25D, false);
	}

	@Override
	public boolean canUse() {
		if (this.mob instanceof HollowStalkerEntity stalker) {
			LivingEntity target = stalker.getTarget();
			if (target instanceof Player player && StalkerPlayerLook.isPlayerLookingAt(stalker, player)) {
				return false;
			}
		}
		return super.canUse();
	}
}