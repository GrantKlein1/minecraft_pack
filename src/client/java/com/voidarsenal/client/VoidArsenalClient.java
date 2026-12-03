package com.voidarsenal.client;

import com.voidarsenal.client.entity.renderer.HaloSentinelRenderer;
import com.voidarsenal.client.entity.renderer.HollowStalkerRenderer;
import com.voidarsenal.client.entity.renderer.VoidRiftEntityRenderer;
import com.voidarsenal.client.armor.VoidArmorEmissivePulse;
import com.voidarsenal.client.network.ModClientPayloads;
import com.voidarsenal.client.particle.ModParticleFactories;
import com.voidarsenal.client.sword.VoidSwordClientVfx;
import com.voidarsenal.entity.ModEntityTypes;
import com.voidarsenal.sword.VoidRiftRegistration;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoidArsenalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeyMappings.register();
		VoidSwordClientVfx.ensureChargeSound();
		ModParticleFactories.register();
		ModClientPayloads.register();
		VoidArmorEmissivePulse.register();
		VoidRiftRegistration.ensureRegistered();
		EntityRendererRegistry.register(ModEntityTypes.HOLLOW_STALKER, HollowStalkerRenderer::new);
		EntityRendererRegistry.register(ModEntityTypes.HALO_SENTINEL, HaloSentinelRenderer::new);
		EntityRendererRegistry.register(VoidRiftRegistration.VOID_RIFT, VoidRiftEntityRenderer::new);
	}
}