package com.voidarsenal.client;

import com.voidarsenal.client.entity.renderer.HollowStalkerRenderer;
import com.voidarsenal.client.armor.VoidArmorClientNetworking;
import com.voidarsenal.client.armor.VoidArmorDashInput;
import com.voidarsenal.client.armor.VoidArmorEmissivePulse;
import com.voidarsenal.client.particle.ModParticleFactories;
import com.voidarsenal.entity.ModEntityTypes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoidArsenalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeyMappings.register();
		ModParticleFactories.register();
		VoidArmorClientNetworking.register();
		VoidArmorEmissivePulse.register();
		VoidArmorDashInput.register();
		EntityRendererRegistry.register(ModEntityTypes.HOLLOW_STALKER, HollowStalkerRenderer::new);
	}
}