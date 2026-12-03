package com.voidarsenal.client.entity.model;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.resources.Identifier;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class HaloSentinelModel extends GeoModel<HaloSentinelEntity> {
	private static final Identifier MODEL = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "halo_sentinel");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/halo_sentinel"
	);
	private static final Identifier GLOW_TEXTURE = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/halo_sentinel_glow"
	);
	private static final Identifier ANIMATIONS = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "halo_sentinel");

	@Override
	public Identifier getModelResource(GeoRenderState renderState) {
		return MODEL;
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		return TEXTURE;
	}

	@Override
	public Identifier getEmissiveTextureResource(GeoRenderState renderState) {
		return GLOW_TEXTURE;
	}

	@Override
	public Identifier getAnimationResource(HaloSentinelEntity animatable) {
		return ANIMATIONS;
	}
}