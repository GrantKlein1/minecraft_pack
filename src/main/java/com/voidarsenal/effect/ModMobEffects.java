package com.voidarsenal.effect;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class ModMobEffects {
	public static final Holder<MobEffect> RADIANCE = register("radiance", new RadianceMobEffect());

	private ModMobEffects() {
	}

	public static void register() {
		// static init
	}

	public static boolean hasRadiance(LivingEntity entity) {
		return entity.hasEffect(RADIANCE);
	}

	private static Holder<MobEffect> register(String path, MobEffect effect) {
		Identifier id = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path);
		MobEffect registered = Registry.register(BuiltInRegistries.MOB_EFFECT, id, effect);
		return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(registered);
	}

	public static final class RadianceMobEffect extends MobEffect {
		public RadianceMobEffect() {
			super(MobEffectCategory.HARMFUL, 0xE8D45C);
		}
	}
}