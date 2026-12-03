package com.voidarsenal.client.armor;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.armor.DawnArmorSets;
import com.voidarsenal.armor.VoidArmorSets;
import com.voidarsenal.item.ModItems;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class VoidArmorWornEmissiveRenderer {
	private static final ResourceKey<EquipmentAsset> VOIDSTEEL_EMISSIVE = emissiveAsset("voidsteel");
	private static final ResourceKey<EquipmentAsset> VOIDHEART_EMISSIVE = emissiveAsset("voidheart");
	private static final ResourceKey<EquipmentAsset> DAWNSTEEL_EMISSIVE = emissiveAsset("dawnsteel");
	private static final ResourceKey<EquipmentAsset> SUNHEART_EMISSIVE = emissiveAsset("sunheart");

	private VoidArmorWornEmissiveRenderer() {
	}

	public static void renderEmissiveTrim(
		EquipmentLayerRenderer equipmentLayerRenderer,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		ItemStack stack,
		EquipmentSlot slot,
		int light,
		HumanoidRenderState state,
		HumanoidModel<HumanoidRenderState> model
	) {
		ArmorSetMatch pieceSet = setForStack(stack);
		if (pieceSet == null) {
			return;
		}

		Integer entityId = VoidArmorEmissivePulse.CURRENT_ENTITY_ID.get();
		if (entityId == null) {
			return;
		}

		Minecraft client = Minecraft.getInstance();
		if (client.level == null || !(client.level.getEntity(entityId) instanceof LivingEntity living)) {
			return;
		}

		ArmorSetMatch fullSet = fullSetWorn(living);
		if (fullSet == null || fullSet.materialId() != pieceSet.materialId()) {
			return;
		}

		float pulse = VoidArmorEmissivePulse.intensityForEntity(entityId, fullSet.materialId());
		if (pulse <= 0.02F) {
			return;
		}

		ResourceKey<EquipmentAsset> emissiveAsset = emissiveForMaterial(fullSet.materialId());
		EquipmentClientInfo.LayerType layerType = slot == EquipmentSlot.LEGS
			? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
			: EquipmentClientInfo.LayerType.HUMANOID;

		equipmentLayerRenderer.renderLayers(
			layerType,
			emissiveAsset,
			model,
			state,
			stack,
			poseStack,
			collector,
			0xF000F0,
			0
		);
	}

	private static ResourceKey<EquipmentAsset> emissiveAsset(String id) {
		return ResourceKey.create(
			EquipmentAssets.ROOT_ID,
			Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, id + "_emissive")
		);
	}

	private static ArmorSetMatch fullSetWorn(LivingEntity living) {
		VoidArmorSets voidSet = VoidArmorSets.fullSetWorn(living);
		if (voidSet != null) {
			return new ArmorSetMatch(voidSet.materialId());
		}
		DawnArmorSets dawnSet = DawnArmorSets.fullSetWorn(living);
		return dawnSet == null ? null : new ArmorSetMatch(dawnSet.materialId());
	}

	private static ResourceKey<EquipmentAsset> emissiveForMaterial(String materialId) {
		return switch (materialId) {
			case "voidsteel" -> VOIDSTEEL_EMISSIVE;
			case "voidheart" -> VOIDHEART_EMISSIVE;
			case "dawnsteel" -> DAWNSTEEL_EMISSIVE;
			case "sunheart" -> SUNHEART_EMISSIVE;
			default -> VOIDSTEEL_EMISSIVE;
		};
	}

	private static ArmorSetMatch setForStack(ItemStack stack) {
		Item item = stack.getItem();
		if (item == ModItems.VOIDSTEEL_HELMET
			|| item == ModItems.VOIDSTEEL_CHESTPLATE
			|| item == ModItems.VOIDSTEEL_LEGGINGS
			|| item == ModItems.VOIDSTEEL_BOOTS) {
			return new ArmorSetMatch(VoidArmorSets.VOIDSTEEL.materialId());
		}
		if (item == ModItems.VOIDHEART_HELMET
			|| item == ModItems.VOIDHEART_CHESTPLATE
			|| item == ModItems.VOIDHEART_LEGGINGS
			|| item == ModItems.VOIDHEART_BOOTS) {
			return new ArmorSetMatch(VoidArmorSets.VOIDHEART.materialId());
		}
		if (item == ModItems.DAWNSTEEL_HELMET
			|| item == ModItems.DAWNSTEEL_CHESTPLATE
			|| item == ModItems.DAWNSTEEL_LEGGINGS
			|| item == ModItems.DAWNSTEEL_BOOTS) {
			return new ArmorSetMatch(DawnArmorSets.DAWNSTEEL.materialId());
		}
		if (item == ModItems.SUNHEART_HELMET
			|| item == ModItems.SUNHEART_CHESTPLATE
			|| item == ModItems.SUNHEART_LEGGINGS
			|| item == ModItems.SUNHEART_BOOTS) {
			return new ArmorSetMatch(DawnArmorSets.SUNHEART.materialId());
		}
		return null;
	}

	private record ArmorSetMatch(String materialId) {
	}
}