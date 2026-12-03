package com.voidarsenal.item;

import com.voidarsenal.sword.VoidSwordSwingConstants;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;

public final class VoidSwordItemProperties {
	public static final SwingAnimation ATTACK_ANIMATION = new SwingAnimation(
		SwingAnimationType.STAB,
		VoidSwordSwingConstants.ATTACK_ANIMATION_TICKS
	);

	private VoidSwordItemProperties() {
	}

	public static Item.Properties apply(Item.Properties properties) {
		return properties.component(DataComponents.ATTACK_ANIMATION, ATTACK_ANIMATION);
	}
}