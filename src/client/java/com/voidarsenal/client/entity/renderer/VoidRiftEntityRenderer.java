package com.voidarsenal.client.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.client.render.VoidBillboards;
import com.voidarsenal.sword.VoidRiftEntity;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class VoidRiftEntityRenderer extends EntityRenderer<VoidRiftEntity, VoidRiftRenderState> {
	private static final Identifier SWIRL_TEXTURE = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/void_rift_swirl.png"
	);
	private static final Identifier CORE_TEXTURE = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/void_rift_core.png"
	);
	private static final RenderType SWIRL = RenderTypes.entityTranslucentEmissive(SWIRL_TEXTURE);
	private static final RenderType CORE = RenderTypes.entityTranslucentEmissive(CORE_TEXTURE);
	private static final int SWIRL_FRAMES = 8;

	public VoidRiftEntityRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.8F;
	}

	@Override
	public VoidRiftRenderState createRenderState() {
		return new VoidRiftRenderState();
	}

	@Override
	protected int getBlockLightLevel(final VoidRiftEntity entity, final BlockPos blockPos) {
		return 15;
	}

	@Override
	public void extractRenderState(VoidRiftEntity entity, VoidRiftRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.ageInTicks = entity.tickCount + partialTick;
		state.lifeFrac = Mth.clamp((VoidRiftEntity.MAX_LIFE - entity.tickCount) / (float) VoidRiftEntity.MAX_LIFE, 0.0F, 1.0F);
	}

	@Override
	public void submit(VoidRiftRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		float pulse = 0.65F + 0.35F * Mth.sin(state.ageInTicks * 0.35F);
		float swirlScale = (2.15F + 0.15F * Mth.sin(state.ageInTicks * 0.2F)) * state.lifeFrac;
		float coreScale = (0.55F + 0.12F * pulse) * state.lifeFrac;

		poseStack.pushPose();
		poseStack.translate(0.0F, 0.35F, 0.0F);
		VoidBillboards.submitAnimatedBillboard(state, poseStack, collector, camera, SWIRL, swirlScale, SWIRL_FRAMES, state.ageInTicks, 0.0F, 1.0F);
		VoidBillboards.submitAnimatedBillboard(state, poseStack, collector, camera, CORE, coreScale, 1, state.ageInTicks, 0.0F, 1.0F);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}