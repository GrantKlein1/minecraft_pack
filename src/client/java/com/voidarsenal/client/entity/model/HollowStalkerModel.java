package com.voidarsenal.client.entity.model;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.resources.Identifier;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class HollowStalkerModel extends GeoModel<HollowStalkerEntity> {
	private static final Identifier MODEL = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "hollow_stalker");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/hollow_stalker"
	);
	private static final Identifier ANIMATIONS = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "hollow_stalker");

	@Override
	public Identifier getModelResource(GeoRenderState renderState) {
		return MODEL;
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		return TEXTURE;
	}

	@Override
	public Identifier getAnimationResource(HollowStalkerEntity animatable) {
		return ANIMATIONS;
	}
}