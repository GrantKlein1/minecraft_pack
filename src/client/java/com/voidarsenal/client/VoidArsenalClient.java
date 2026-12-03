package com.voidarsenal.client;

import com.voidarsenal.client.entity.renderer.HollowStalkerRenderer;
import com.voidarsenal.client.sword.VoidSwordClientInput;
import com.voidarsenal.client.network.ModClientPayloads;
import com.voidarsenal.client.particle.ModParticleFactories;
import com.voidarsenal.entity.ModEntityTypes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoidArsenalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeyMappings.register();
		VoidSwordClientInput.register();
		ModParticleFactories.register();
		ModClientPayloads.register();
		EntityRendererRegistry.register(ModEntityTypes.HOLLOW_STALKER, HollowStalkerRenderer::new);
	}
}