package com.voidarsenal.client.armor;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.armor.VoidArmorSets;
import com.voidarsenal.item.ModItems;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class VoidArmorWornEmissiveRenderer {
	private static final ResourceKey<EquipmentAsset> VOIDSTEEL_EMISSIVE = emissiveAsset("voidsteel");
	private static final ResourceKey<EquipmentAsset> VOIDHEART_EMISSIVE = emissiveAsset("voidheart");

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
		VoidArmorSets pieceSet = setForStack(stack);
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

		VoidArmorSets fullSet = VoidArmorSets.fullSetWorn(living);
		if (fullSet != pieceSet) {
			return;
		}

		float pulse = VoidArmorEmissivePulse.intensityForEntity(entityId, fullSet.materialId());
		if (pulse <= 0.02F) {
			return;
		}

		ResourceKey<EquipmentAsset> emissiveAsset = fullSet == VoidArmorSets.VOIDSTEEL ? VOIDSTEEL_EMISSIVE : VOIDHEART_EMISSIVE;
		EquipmentClientInfo.LayerType layerType = slot == EquipmentSlot.LEGS
			? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
			: EquipmentClientInfo.LayerType.HUMANOID;

		int alpha = Math.min(255, Math.max(40, Math.round(pulse * 255.0F)));
		int tint = ARGB.color(alpha, 255, 255, 255);

		equipmentLayerRenderer.renderLayers(
			layerType,
			emissiveAsset,
			model,
			state,
			stack,
			poseStack,
			collector,
			LightTexture.FULL_BRIGHT,
			0,
			tint
		);
	}

	private static ResourceKey<EquipmentAsset> emissiveAsset(String id) {
		return ResourceKey.create(
			EquipmentAssets.ROOT_ID,
			Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, id + "_emissive")
		);
	}

	private static VoidArmorSets setForStack(ItemStack stack) {
		Item item = stack.getItem();
		if (item == ModItems.VOIDSTEEL_HELMET
			|| item == ModItems.VOIDSTEEL_CHESTPLATE
			|| item == ModItems.VOIDSTEEL_LEGGINGS
			|| item == ModItems.VOIDSTEEL_BOOTS) {
			return VoidArmorSets.VOIDSTEEL;
		}
		if (item == ModItems.VOIDHEART_HELMET
			|| item == ModItems.VOIDHEART_CHESTPLATE
			|| item == ModItems.VOIDHEART_LEGGINGS
			|| item == ModItems.VOIDHEART_BOOTS) {
			return VoidArmorSets.VOIDHEART;
		}
		return null;
	}
}