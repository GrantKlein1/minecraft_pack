package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.client.entity.model.HollowStalkerModel;
import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import com.geckolib.renderer.GeoEntityRenderer;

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
	protected void extractRenderState(HollowStalkerEntity entity, LivingEntityRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.alpha = StalkerRenderEffects.computeOpacity(entity);
	}
}