package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.client.entity.model.HollowStalkerModel;
import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import com.geckolib.renderer.GeoEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;

public class HollowStalkerGeoRenderer extends GeoEntityRenderer<HollowStalkerEntity, LivingEntityRenderState> {
	static {
		StalkerScreenShake.ensureRegistered();
		StalkerLungeVfxTracker.ensureRegistered();
	}

	public HollowStalkerGeoRenderer(EntityRendererProvider.Context renderManager) {
		super(renderManager, new HollowStalkerModel());
		this.shadowRadius = 0.5F;
	}

	@Override
	public void render(LivingEntityRenderState renderState, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector submitter, net.minecraft.client.renderer.CameraRenderState cameraState) {
		float opacity = StalkerRenderEffects.readOpacity(renderState);
		if (opacity < 0.999F) {
			com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, opacity);
		}
		super.render(renderState, poseStack, submitter, cameraState);
		if (opacity < 0.999F) {
			com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		}
	}
}