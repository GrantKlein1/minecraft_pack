package com.voidarsenal.client.dawnblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.voidarsenal.VoidArsenalMod;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class DawnbladeAegisDomeRenderer {
	public static final float AEGIS_RADIUS = 4.5F;
	private static final Identifier DOME_TEXTURE = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/aegis_dome.png"
	);
	private static final RenderType DOME = RenderTypes.entityTranslucentEmissive(DOME_TEXTURE);

	private DawnbladeAegisDomeRenderer() {
	}

	public static void register() {
		WorldRenderEvents.AFTER_ENTITIES.register(DawnbladeAegisDomeRenderer::render);
	}

	private static void render(WorldRenderContext context) {
		if (!DawnbladeClientVfx.isAegisDomeActive()) {
			return;
		}
		Vec3 center = DawnbladeClientVfx.aegisDomeCenter();
		if (center == null) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		Vec3 cam = context.camera().position();
		PoseStack poseStack = context.matrixStack();
		MultiBufferSource buffers = context.consumers();
		if (poseStack == null || buffers == null) {
			return;
		}

		float age = DawnbladeClientVfx.aegisDomeAgeTicks();
		float pulse = 0.55F + 0.12F * Mth.sin(age * 0.22F);
		int alphaColor = (int) (pulse * 90.0F) << 24 | 0xFFE8B040;

		poseStack.pushPose();
		poseStack.translate(center.x - cam.x, center.y - cam.y, center.z - cam.z);
		submitHemisphereShell(poseStack, buffers.getBuffer(DOME), AEGIS_RADIUS, alphaColor);
		poseStack.popPose();
	}

	private static void submitHemisphereShell(PoseStack poseStack, VertexConsumer consumer, float radius, int color) {
		int stacks = 12;
		int slices = 24;
		for (int i = 0; i <= stacks; i++) {
			float v0 = i / (float) stacks;
			float v1 = (i + 1) / (float) stacks;
			float phi0 = v0 * Mth.HALF_PI;
			float phi1 = v1 * Mth.HALF_PI;
			for (int j = 0; j < slices; j++) {
				float u0 = j / (float) slices;
				float u1 = (j + 1) / (float) slices;
				float theta0 = u0 * Mth.TWO_PI;
				float theta1 = u1 * Mth.TWO_PI;
				emitQuad(
					poseStack,
					consumer,
					spherical(phi0, theta0, radius),
					spherical(phi0, theta1, radius),
					spherical(phi1, theta1, radius),
					spherical(phi1, theta0, radius),
					color,
					u0,
					u1,
					v0,
					v1
				);
			}
		}
	}

	private static Vec3 spherical(float phi, float theta, float radius) {
		float sinPhi = Mth.sin(phi);
		return new Vec3(
			sinPhi * Mth.cos(theta) * radius,
			Mth.cos(phi) * radius,
			sinPhi * Mth.sin(theta) * radius
		);
	}

	private static void emitQuad(
		PoseStack poseStack,
		VertexConsumer consumer,
		Vec3 p0,
		Vec3 p1,
		Vec3 p2,
		Vec3 p3,
		int color,
		float u0,
		float u1,
		float v0,
		float v1
	) {
		PoseStack.Pose pose = poseStack.last();
		vertex(consumer, pose, p0, color, u0, v1);
		vertex(consumer, pose, p1, color, u1, v1);
		vertex(consumer, pose, p2, color, u1, v0);
		vertex(consumer, pose, p3, color, u0, v0);
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p, int color, float u, float v) {
		consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
			.setColor(color)
			.setUv(u, v)
			.setOverlay(0)
			.setLight(0xF000F0)
			.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

}