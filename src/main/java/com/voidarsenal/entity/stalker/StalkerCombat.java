package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class StalkerCombat {
	private static final int LUNGE_VISUAL_TICKS = 14;
	private static final int SLOWNESS_TICKS = 55;

	private StalkerCombat() {
	}

	public static boolean performMeleeAttack(HollowStalkerEntity stalker, ServerLevel level, LivingEntity target) {
		Vec3 dir = target.position().subtract(stalker.position()).normalize().scale(0.65D);
		stalker.setDeltaMovement(dir.x, 0.12D, dir.z);
		stalker.beginLungeVisuals(LUNGE_VISUAL_TICKS);
		StalkerNetworkEffects.playLungeVfx(stalker, target);
		float damage = (float) stalker.getAttributeValue(Attributes.ATTACK_DAMAGE);
		boolean hurt = target.hurtServer(level, stalker.damageSources().mobAttack(stalker), damage);
		if (hurt) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_TICKS, 0, false, true, true));
		}
		return hurt;
	}

	public static void tickLungeVisuals(HollowStalkerEntity stalker) {
		int ticks = stalker.getLungeVisualTicks();
		if (ticks <= 0) {
			return;
		}
		stalker.setLungeVisualTicks(ticks - 1);
		if (stalker.getLungeVisualTicks() == 0) {
			stalker.getEntityData().set(StalkerSynchedData.LUNGING, false);
		}
	}
}