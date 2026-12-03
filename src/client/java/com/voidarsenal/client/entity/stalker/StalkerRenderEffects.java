package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;

public final class StalkerRenderEffects {
	private static final float MIN_ALPHA = 0.38F;
	private static final float MAX_ALPHA = 1.0F;

	private StalkerRenderEffects() {
	}

	public static float computeOpacity(HollowStalkerEntity stalker) {
		int blockLight = stalker.level().getBrightness(LightLayer.BLOCK, stalker.blockPosition());
		int skyLight = stalker.level().getBrightness(LightLayer.SKY, stalker.blockPosition());
		int light = Math.max(blockLight, skyLight);
		float lightFactor = Mth.clamp(light / 15.0F, 0.0F, 1.0F);
		return Mth.lerp(lightFactor, MIN_ALPHA, MAX_ALPHA);
	}
}