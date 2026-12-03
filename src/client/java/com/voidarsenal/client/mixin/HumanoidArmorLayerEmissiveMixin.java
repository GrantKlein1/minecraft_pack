package com.voidarsenal.client.mixin;

import com.voidarsenal.client.armor.VoidArmorWornEmissiveRenderer;

import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerEmissiveMixin<S extends HumanoidRenderState, M extends HumanoidModel<S>, A extends HumanoidModel<S>> {
	private static final String RENDER_ARMOR_PIECE =
		"renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V";

	@Shadow
	@Final
	private ArmorModelSet<A> modelSet;

	@Shadow
	@Final
	private ArmorModelSet<A> babyModelSet;

	@Shadow
	@Final
	private EquipmentLayerRenderer equipmentRenderer;

	@Inject(method = RENDER_ARMOR_PIECE, at = @At("RETURN"), require = 0)
	private void voidarsenal$emissiveTrim(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		ItemStack stack,
		EquipmentSlot slot,
		int light,
		S state,
		CallbackInfo ci
	) {
		if (!HumanoidArmorLayer.shouldRender(stack, slot)) {
			return;
		}

		A armorModel = (state.isBaby ? babyModelSet : modelSet).get(slot);
		@SuppressWarnings("unchecked")
		HumanoidModel<HumanoidRenderState> model = (HumanoidModel<HumanoidRenderState>) armorModel;
		VoidArmorWornEmissiveRenderer.renderEmissiveTrim(
			equipmentRenderer,
			poseStack,
			collector,
			stack,
			slot,
			light,
			state,
			model
		);
	}
}