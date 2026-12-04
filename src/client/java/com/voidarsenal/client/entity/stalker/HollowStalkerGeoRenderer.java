package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.client.entity.model.HollowStalkerModel;
import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

public class HollowStalkerGeoRenderer extends GeoEntityRenderer<HollowStalkerEntity, LivingEntityRenderState> {
	private static final Identifier GLOWMASK = Identifier.fromNamespaceAndPath(
		VoidArsenalMod.MOD_ID,
		"textures/entity/hollow_stalker_glowmask"
	);

	static {
		StalkerScreenShake.ensureRegistered();
		StalkerLungeVfxTracker.ensureRegistered();
	}

	public HollowStalkerGeoRenderer(EntityRendererProvider.Context renderManager) {
		super(renderManager, new HollowStalkerModel());
		this.shadowRadius = 0.65F;
		this.withRenderLayer(new AutoGlowingGeoLayer<>(this) {
			@Override
			protected Identifier getTextureResource(LivingEntityRenderState renderState) {
				return GLOWMASK;
			}
		});
	}

	@Override
	public void extractRenderState(HollowStalkerEntity entity, LivingEntityRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.scale = StalkerRenderEffects.computeOpacity(entity);
	}
}