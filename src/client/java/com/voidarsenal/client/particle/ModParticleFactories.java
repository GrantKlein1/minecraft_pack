package com.voidarsenal.client.particle;

import com.voidarsenal.particle.ModParticles;

import net.minecraft.client.particle.EndRodParticle;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;

public final class ModParticleFactories {
	private ModParticleFactories() {
	}

	public static void register() {
		ParticleFactoryRegistry.getInstance().register(ModParticles.VOID_MOTE, EndRodParticle.Provider::new);
	}
}