package com.voidarsenal.item;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.tag.ModTags;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class ModArmorMaterials {
	public static final ResourceKey<EquipmentAsset> VOIDSTEEL_ASSET = ResourceKey.create(
		EquipmentAssets.ROOT_ID,
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "voidsteel")
	);

	private static final Map<ArmorType, Integer> VOIDSTEEL_DEFENSE = new EnumMap<>(ArmorType.class);

	static {
		VOIDSTEEL_DEFENSE.put(ArmorType.HELMET, 3);
		VOIDSTEEL_DEFENSE.put(ArmorType.CHESTPLATE, 8);
		VOIDSTEEL_DEFENSE.put(ArmorType.LEGGINGS, 6);
		VOIDSTEEL_DEFENSE.put(ArmorType.BOOTS, 3);
	}

	public static final Holder<ArmorMaterial> VOIDSTEEL = Holder.direct(
		new ArmorMaterial(
			35,
			VOIDSTEEL_DEFENSE,
			12,
			SoundEvents.ARMOR_EQUIP_NETHERITE,
			2.5F,
			0.0F,
			ModTags.REPAIRS_VOIDSTEEL,
			VOIDSTEEL_ASSET
		)
	);

	private ModArmorMaterials() {
	}
}