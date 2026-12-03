package com.voidarsenal.client.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidarsenal.sword.VoidRiftEntity;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Placeholder renderer until void-rift VFX ships. Prevents a null renderer NPE in {@code EntityRenderDispatcher}.
 */
public final class VoidRiftEntityRenderer extends EntityRenderer<VoidRiftEntity, EntityRenderState> {
	public VoidRiftEntityRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public EntityRenderState createRenderState() {
		return new EntityRenderState();
	}

	@Override
	public void extractRenderState(VoidRiftEntity entity, EntityRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
	}

	@Override
	public void submit(EntityRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
		// Intentionally empty: rift is particle-driven on the server for now.
	}
}