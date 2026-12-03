package com.voidarsenal.client.entity.sentinel;

import com.voidarsenal.client.entity.model.HaloSentinelModel;
import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

public class HaloSentinelGeoRenderer extends GeoEntityRenderer<HaloSentinelEntity, LivingEntityRenderState> {
	public HaloSentinelGeoRenderer(EntityRendererProvider.Context renderManager) {
		super(renderManager, new HaloSentinelModel());
		this.shadowRadius = 0.5F;
		this.withRenderLayer(new HaloSentinelEmissiveGeoLayer(this));
	}

	@Override
	public void extractRenderState(HaloSentinelEntity entity, LivingEntityRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
	}
}