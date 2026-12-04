package com.voidarsenal.client.mixin;

import com.voidarsenal.client.armor.VoidArmorEmissivePulse;
import com.voidarsenal.client.dawnblade.DawnbladeAegisDomeRenderer;

import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererEntityIdMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("HEAD"),
		require = 0
	)
	private void voidarsenal$beginEntityId(T entity, S state, float partialTick, CallbackInfo ci) {
		VoidArmorEmissivePulse.CURRENT_ENTITY_ID.set(entity.getId());
	}

	@Inject(
		method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At("RETURN"),
		require = 0
	)
	private void voidarsenal$endEntityId(
		S state,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		CameraRenderState camera,
		CallbackInfo ci
	) {
		Integer entityId = VoidArmorEmissivePulse.CURRENT_ENTITY_ID.get();
		if (entityId != null) {
			DawnbladeAegisDomeRenderer.submitDome(entityId, poseStack, collector, camera);
		}
		VoidArmorEmissivePulse.CURRENT_ENTITY_ID.remove();
	}
}