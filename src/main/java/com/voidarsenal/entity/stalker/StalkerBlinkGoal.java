package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.particle.ModParticles;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class StalkerBlinkGoal extends Goal {
	private static final int COOLDOWN_TICKS = 200;

	private final HollowStalkerEntity stalker;
	private int cooldownTicks;

	public StalkerBlinkGoal(HollowStalkerEntity stalker) {
		this.stalker = stalker;
		this.setFlags(EnumSet.of(Flag.MOVE));
		this.cooldownTicks = stalker.getRandom().nextInt(COOLDOWN_TICKS / 2);
	}

	@Override
	public boolean canUse() {
		if (this.cooldownTicks > 0) {
			return false;
		}
		LivingEntity target = this.stalker.getTarget();
		if (!(target instanceof Player player)) {
			return false;
		}
		if (StalkerPlayerLook.isPlayerLookingAt(this.stalker, player)) {
			return false;
		}
		if (!this.stalker.getSensing().hasLineOfSight(player)) {
			return false;
		}
		double distance = this.stalker.distanceToSqr(player);
		return distance > 9.0D && distance < 400.0D;
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}

	@Override
	public void start() {
		if (this.stalker.level().isClientSide()) {
			return;
		}
		LivingEntity target = this.stalker.getTarget();
		if (!(target instanceof Player player)) {
			return;
		}
		Vec3 behind = player.position().subtract(player.getViewVector(1.0F).scale(2.2D));
		if (this.stalker.level() instanceof ServerLevel level) {
			StalkerNetworkEffects.spawnVoidCrumble(this.stalker, level, ParticleCounts.scaled(8));
			level.sendParticles(
				ModParticles.VOID_MOTE,
				this.stalker.getX(),
				this.stalker.getY() + this.stalker.getBbHeight() * 0.5D,
				this.stalker.getZ(),
				ParticleCounts.scaled(12),
				0.2D,
				0.6D,
				0.2D,
				0.05D
			);
		}
		this.stalker.getNavigation().stop();
		this.stalker.teleportTo(behind.x, behind.y, behind.z);
		float facing = player.getYRot() + 180.0F;
		this.stalker.setYRot(facing);
		this.stalker.setYBodyRot(facing);
		this.stalker.setYHeadRot(facing);
		this.cooldownTicks = COOLDOWN_TICKS;
	}

	@Override
	public void tick() {
		if (this.cooldownTicks > 0) {
			this.cooldownTicks--;
		}
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}
}