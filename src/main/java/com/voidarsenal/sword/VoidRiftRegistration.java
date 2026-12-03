package com.voidarsenal.sword;

import com.voidarsenal.entity.ModEntityTypeIds;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

public final class VoidRiftRegistration {
	public static EntityType<VoidRiftEntity> VOID_RIFT;
	private static boolean registered;

	private VoidRiftRegistration() {
	}

	public static void ensureRegistered() {
		if (registered) {
			return;
		}
		register();
		registered = true;
	}

	private static void register() {
		VOID_RIFT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ModEntityTypeIds.VOID_RIFT,
			EntityType.Builder.<VoidRiftEntity>of(VoidRiftEntity::new, net.minecraft.world.entity.MobCategory.MISC)
				.sized(0.5F, 0.5F)
				.clientTrackingRange(64)
				.updateInterval(1)
				.fireImmune()
				.build(ModEntityTypeIds.VOID_RIFT)
		);
	}
}