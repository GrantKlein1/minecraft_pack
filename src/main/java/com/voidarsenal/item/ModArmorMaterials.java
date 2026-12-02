package com.voidarsenal.item;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.tag.ModTags;

import java.util.Map;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class ModArmorMaterials {
	public static final int VOIDSTEEL_BASE_DURABILITY = 35;

	public static final ResourceKey<EquipmentAsset> VOIDSTEEL_ASSET = ResourceKey.create(
		EquipmentAssets.ROOT_ID,
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "voidsteel")
	);

	public static final int VOIDHEART_BASE_DURABILITY = 36;

	public static final ResourceKey<EquipmentAsset> VOIDHEART_ASSET = ResourceKey.create(
		EquipmentAssets.ROOT_ID,
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "voidheart")
	);

	public static final ArmorMaterial VOIDHEART = new ArmorMaterial(
		VOIDHEART_BASE_DURABILITY,
		Map.of(
			ArmorType.HELMET, 3,
			ArmorType.CHESTPLATE, 8,
			ArmorType.LEGGINGS, 6,
			ArmorType.BOOTS, 3
		),
		14,
		SoundEvents.ARMOR_EQUIP_NETHERITE,
		3.0F,
		0.1F,
		ModTags.REPAIRS_VOIDHEART,
		VOIDHEART_ASSET
	);

	public static final ArmorMaterial VOIDSTEEL = new ArmorMaterial(
		VOIDSTEEL_BASE_DURABILITY,
		Map.of(
			ArmorType.HELMET, 3,
			ArmorType.CHESTPLATE, 8,
			ArmorType.LEGGINGS, 6,
			ArmorType.BOOTS, 3
		),
		12,
		SoundEvents.ARMOR_EQUIP_NETHERITE,
		2.5F,
		0.0F,
		ModTags.REPAIRS_VOIDSTEEL,
		VOIDSTEEL_ASSET
	);

	private ModArmorMaterials() {
	}
}