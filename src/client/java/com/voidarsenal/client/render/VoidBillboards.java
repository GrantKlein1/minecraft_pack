package com.voidarsenal.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class VoidBillboards {
	private VoidBillboards() {
	}

	public static void submitAnimatedBillboard(
		EntityRenderState state,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		CameraRenderState camera,
		RenderType renderType,
		float scale,
		int frameCount,
		float ageInTicks,
		float u0,
		float u1
	) {
		int frame = ((int) (ageInTicks / 2.0F)) % frameCount;
		float v0 = frame / (float) frameCount;
		float v1 = (frame + 1) / (float) frameCount;

		poseStack.pushPose();
		poseStack.scale(scale, scale, scale);
		poseStack.rotate(camera.orientation);
		collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> buildQuad(state, pose, buffer, -1, u0, u1, v0, v1));
		if (state.outlineColor != 0 && renderType.outline().isPresent()) {
			collector.submitCustomGeometry(
				poseStack,
				renderType.outline().get(),
				(pose, buffer) -> buildQuad(state, pose, buffer, state.outlineColor, u0, u1, v0, v1)
			);
		}
		poseStack.popPose();
	}

	private static void buildQuad(
		EntityRenderState state,
		PoseStack.Pose pose,
		VertexConsumer buffer,
		int color,
		float u0,
		float u1,
		float v0,
		float v1
	) {
		vertex(buffer, pose, state.lightCoords, -0.5F, 0.0F, u0, v1, color);
		vertex(buffer, pose, state.lightCoords, 0.5F, 0.0F, u1, v1, color);
		vertex(buffer, pose, state.lightCoords, 0.5F, 1.0F, u1, v0, color);
		vertex(buffer, pose, state.lightCoords, -0.5F, 1.0F, u0, v0, color);
	}

	private static void vertex(
		VertexConsumer builder,
		PoseStack.Pose pose,
		int lightCoords,
		float x,
		float y,
		float u,
		float v,
		int color
	) {
		builder.addVertex(pose, x, y - 0.5F, 0.0F)
			.setColor(color)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(lightCoords)
			.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}