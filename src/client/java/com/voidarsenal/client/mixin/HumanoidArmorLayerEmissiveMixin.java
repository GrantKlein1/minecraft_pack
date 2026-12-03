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
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerEmissiveMixin<S extends HumanoidRenderState, M extends HumanoidModel<S>, A extends HumanoidModel<S>> {
	@Shadow
	@Final
	private EquipmentLayerRenderer equipmentLayerRenderer;

	@Shadow
	@Final
	private A innerModel;

	@Shadow
	@Final
	private A outerModel;

	@Shadow
	@Final
	private A headModel;

	@Shadow
	@Final
	private A feetModel;

	@Inject(
		method = "renderArmorPiece",
		at = @At("RETURN")
	)
	private void voidarsenal$emissiveTrim(
		PoseStack poseStack,
		SubmitNodeCollector collector,
		ItemStack stack,
		EquipmentSlot slot,
		int light,
		S state,
		CallbackInfo ci
	) {
		A armorModel = switch (slot) {
			case HEAD -> headModel;
			case CHEST -> outerModel;
			case LEGS -> innerModel;
			case FEET -> feetModel;
			default -> null;
		};
		if (armorModel == null) {
			return;
		}
		@SuppressWarnings("unchecked")
		HumanoidModel<HumanoidRenderState> model = (HumanoidModel<HumanoidRenderState>) armorModel;
		VoidArmorWornEmissiveRenderer.renderEmissiveTrim(
			equipmentLayerRenderer,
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