package com.voidarsenal.client.entity.renderer;

import com.voidarsenal.client.entity.model.HollowStalkerModel;
import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import com.geckolib.renderer.GeoEntityRenderer;

public class HollowStalkerRenderer extends GeoEntityRenderer<HollowStalkerEntity, LivingEntityRenderState> {
	public HollowStalkerRenderer(EntityRendererProvider.Context renderManager) {
		super(renderManager, new HollowStalkerModel());
		this.shadowRadius = 0.5F;
	}
}