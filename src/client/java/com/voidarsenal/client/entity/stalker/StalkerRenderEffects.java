package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.entity.stalker.StalkerSynchedData;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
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

	public static float readOpacity(LivingEntityRenderState state) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return MAX_ALPHA;
		}
		for (var entity : client.level.getEntitiesOfClass(HollowStalkerEntity.class, new net.minecraft.world.phys.AABB(state.x - 0.5, state.y - 0.5, state.z - 0.5, state.x + 0.5, state.y + 2.0, state.z + 0.5))) {
			float opacity = computeOpacity(entity);
			if (entity.getEntityData().get(StalkerSynchedData.CREEPING)) {
				return Math.min(opacity, MIN_ALPHA + 0.12F);
			}
			return opacity;
		}
		return MAX_ALPHA;
	}
}