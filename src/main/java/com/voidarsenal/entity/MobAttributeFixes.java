package com.voidarsenal.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Keeps designer follow range stable after vanilla dimension/scale attribute adjustments. */
public final class MobAttributeFixes {
	private MobAttributeFixes() {
	}

	public static void pinFollowRange(LivingEntity mob, double blocks) {
		var scale = mob.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.setBaseValue(1.0D);
		}
		var instance = mob.getAttribute(Attributes.FOLLOW_RANGE);
		if (instance != null) {
			instance.setBaseValue(blocks);
		}
	}
}