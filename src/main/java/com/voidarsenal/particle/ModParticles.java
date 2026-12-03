package com.voidarsenal.particle;

import com.voidarsenal.VoidArsenalMod;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;

public final class ModParticles {
	public static final SimpleParticleType VOID_MOTE = register("void_mote");

	private ModParticles() {
	}

	public static void register() {
		// Triggers static initializers.
	}

	private static SimpleParticleType register(String path) {
		Identifier id = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path);
		return Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, FabricParticleTypes.simple(true));
	}
}