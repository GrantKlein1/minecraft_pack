package com.voidarsenal.client.entity.model;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.resources.Identifier;

import com.geckolib.model.GeoModel;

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
	public Identifier getModelResource(HaloSentinelEntity animatable) {
		return MODEL;
	}

	@Override
	public Identifier getTextureResource(HaloSentinelEntity animatable) {
		return TEXTURE;
	}

	@Override
	public Identifier getAnimationResource(HaloSentinelEntity animatable) {
		return ANIMATIONS;
	}

	@Override
	public Identifier getEmissiveTexture(HaloSentinelEntity animatable) {
		return GLOW_TEXTURE;
	}
}