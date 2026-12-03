package com.voidarsenal.item;

import com.voidarsenal.sword.VoidSwordSwingConstants;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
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
		ItemLore lore = new ItemLore(List.of(
			Component.translatable("item.voidarsenal.void_sword.lore.sentinel")
		));
		return properties
			.component(DataComponents.ATTACK_ANIMATION, ATTACK_ANIMATION)
			.component(DataComponents.LORE, lore);
	}
}