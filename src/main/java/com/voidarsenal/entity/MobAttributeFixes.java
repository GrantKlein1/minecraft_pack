package com.voidarsenal.entity;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;

/** Keeps designer follow range stable after vanilla dimension/scale attribute adjustments. */
public final class MobAttributeFixes {
	private MobAttributeFixes() {
	}

	public static void pinFollowRange(LivingEntity mob, double blocks) {
		pinBaseAttribute(mob, Attributes.SCALE, 1.0D);
		pinBaseAttribute(mob, Attributes.FOLLOW_RANGE, blocks);
	}

	private static void pinBaseAttribute(LivingEntity mob, Holder<Attribute> attribute, double baseValue) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		List<AttributeModifier> modifiers = new ArrayList<>(instance.getModifiers());
		for (AttributeModifier modifier : modifiers) {
			instance.removeModifier(modifier.id());
		}
		instance.setBaseValue(baseValue);
	}
}