package com.voidarsenal.entity.stalker;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class StalkerPlayerLook {
	private static final double LOOK_DOT_THRESHOLD = 0.95D;

	private StalkerPlayerLook() {
	}

	public static boolean isPlayerLookingAt(LivingEntity target, Player player) {
		Vec3 view = player.getViewVector(1.0F).normalize();
		Vec3 toTarget = new Vec3(
			target.getX() - player.getX(),
			target.getEyeY() - player.getEyeY(),
			target.getZ() - player.getZ()
		);
		double distance = toTarget.length();
		if (distance < 0.01D) {
			return true;
		}
		Vec3 toTargetNormalized = toTarget.scale(1.0D / distance);
		double dot = view.dot(toTargetNormalized);
		return dot > LOOK_DOT_THRESHOLD && player.hasLineOfSight(target);
	}
}