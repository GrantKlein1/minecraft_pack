package com.voidarsenal.item;

import com.voidarsenal.dawnblade.DawnbladeSwingConstants;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.SwingAnimation;

public final class DawnbladeItemProperties {
	public static final SwingAnimation ATTACK_ANIMATION = new SwingAnimation(
		SwingAnimationType.STAB,
		DawnbladeSwingConstants.ATTACK_ANIMATION_TICKS
	);

	private DawnbladeItemProperties() {
	}

	public static Item.Properties apply(Item.Properties properties) {
		ItemLore lore = new ItemLore(List.of(
			Component.translatable("item.voidarsenal.dawnblade.lore.radiance"),
			Component.translatable("item.voidarsenal.dawnblade.lore.sunburst"),
			Component.translatable("item.voidarsenal.dawnblade.lore.aegis"),
			Component.translatable("item.voidarsenal.dawnblade.lore.stalker")
		));
		return properties
			.component(DataComponents.ATTACK_ANIMATION, ATTACK_ANIMATION)
			.component(DataComponents.LORE, lore);
	}
}