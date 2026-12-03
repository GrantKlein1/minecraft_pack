package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SwingAnimation;
import net.minecraft.world.phys.Vec3;

public class StalkerLungeAttackGoal extends MeleeAttackGoal {
	private static final int LUNGE_TICKS = 14;
	private static final int SLOWNESS_TICKS = 55;

	private final HollowStalkerEntity stalker;
	private int lungeTicks;
	private boolean lungedThisSwing;

	public StalkerLungeAttackGoal(HollowStalkerEntity stalker) {
		super(stalker, 1.25D, false);
		this.stalker = stalker;
	}

	@Override
	public boolean canUse() {
		LivingEntity target = this.stalker.getTarget();
		if (target instanceof Player player && StalkerPlayerLook.isPlayerLookingAt(this.stalker, player)) {
			return false;
		}
		return super.canUse();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.lungeTicks > 0) {
			this.lungeTicks--;
			if (this.lungeTicks == 0) {
				this.stalker.getEntityData().set(StalkerSynchedData.LUNGING, false);
			}
		}
	}

	@Override
	protected void checkAndPerformAttack(LivingEntity target, double distanceToTarget) {
		if (distanceToTarget <= this.getAttackReachSqr() && this.isTimeToAttack()) {
			this.resetAttackCooldown();
			this.mob.swing(InteractionHand.MAIN_HAND);
			if (!this.lungedThisSwing) {
				this.beginLunge(target);
				this.lungedThisSwing = true;
			}
			if (this.mob.level() instanceof ServerLevel serverLevel && this.mob.doHurtTarget(serverLevel, target)) {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_TICKS, 0, false, true, true));
			}
		} else if (distanceToTarget > this.getAttackReachSqr()) {
			this.lungedThisSwing = false;
		}
	}

	private void beginLunge(LivingEntity target) {
		Vec3 dir = target.position().subtract(this.stalker.position()).normalize().scale(0.65D);
		this.stalker.setDeltaMovement(dir.x, 0.12D, dir.z);
		this.lungeTicks = LUNGE_TICKS;
		StalkerNetworkEffects.playLungeVfx(this.stalker, target);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}