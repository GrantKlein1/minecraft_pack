package com.voidarsenal.armor;

import com.voidarsenal.item.ModItems;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum DawnArmorSets {
	DAWNSTEEL,
	SUNHEART;

	public static DawnArmorSets fullSetWorn(LivingEntity entity) {
		if (isFullSet(entity, ModItems.DAWNSTEEL_HELMET, ModItems.DAWNSTEEL_CHESTPLATE, ModItems.DAWNSTEEL_LEGGINGS, ModItems.DAWNSTEEL_BOOTS)) {
			return DAWNSTEEL;
		}
		if (isFullSet(entity, ModItems.SUNHEART_HELMET, ModItems.SUNHEART_CHESTPLATE, ModItems.SUNHEART_LEGGINGS, ModItems.SUNHEART_BOOTS)) {
			return SUNHEART;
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

	private DawnArmorSets() {
	}
}