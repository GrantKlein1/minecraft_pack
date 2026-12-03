package com.voidarsenal.client.entity.sentinel;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

/// GeckoLib derives emissive paths from `*.png` → `*_glowmask.png`, but entity texture ids omit `.png`.
public class HaloSentinelEmissiveGeoLayer extends AutoGlowingGeoLayer<HaloSentinelEntity, Void, LivingEntityRenderState> {
	private static final Identifier GLOWMASK = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/halo_sentinel_glowmask"
	);

	public HaloSentinelEmissiveGeoLayer(GeoEntityRenderer<HaloSentinelEntity, LivingEntityRenderState> renderer) {
		super(renderer);
	}

	@Override
	protected Identifier getTextureResource(LivingEntityRenderState renderState) {
		return GLOWMASK;
	}
}