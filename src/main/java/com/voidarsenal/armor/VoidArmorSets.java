package com.voidarsenal.armor;

import com.voidarsenal.item.ModItems;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum VoidArmorSets {
	VOIDSTEEL,
	VOIDHEART;

	public static VoidArmorSets fullSetWorn(LivingEntity entity) {
		if (isFullSet(entity, ModItems.VOIDSTEEL_HELMET, ModItems.VOIDSTEEL_CHESTPLATE, ModItems.VOIDSTEEL_LEGGINGS, ModItems.VOIDSTEEL_BOOTS)) {
			return VOIDSTEEL;
		}
		if (isFullSet(entity, ModItems.VOIDHEART_HELMET, ModItems.VOIDHEART_CHESTPLATE, ModItems.VOIDHEART_LEGGINGS, ModItems.VOIDHEART_BOOTS)) {
			return VOIDHEART;
		}
		return null;
	}

	public String materialId() {
		return name().toLowerCase();
	}

	private static boolean isFullSet(LivingEntity entity, Item helmet, Item chest, Item legs, Item boots) {
		return stackIs(entity, EquipmentSlot.HEAD, helmet)
			&& stackIs(entity, EquipmentSlot.CHEST, chest)
			&& stackIs(entity, EquipmentSlot.LEGS, legs)
			&& stackIs(entity, EquipmentSlot.FEET, boots);
	}

	private static boolean stackIs(LivingEntity entity, EquipmentSlot slot, Item expected) {
		ItemStack stack = entity.getItemBySlot(slot);
		return !stack.isEmpty() && stack.is(expected);
	}

	private VoidArmorSets() {
	}
}