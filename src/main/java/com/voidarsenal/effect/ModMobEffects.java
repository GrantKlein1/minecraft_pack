package com.voidarsenal.effect;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class ModMobEffects {
	public static final MobEffect RADIANCE = register(
		"radiance",
		new MobEffect(MobEffectCategory.HARMFUL, 0xE8D45C)
	);

	private ModMobEffects() {
	}

	public static void register() {
		// static init
	}

	private static MobEffect register(String path, MobEffect effect) {
		return Registry.register(
			BuiltInRegistries.MOB_EFFECT,
			Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path),
			effect
		);
	}

	public static boolean hasRadiance(LivingEntity entity) {
		return entity.hasEffect(RADIANCE);
	}
}