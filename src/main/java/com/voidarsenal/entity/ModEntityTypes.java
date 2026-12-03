package com.voidarsenal.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {
	public static EntityType<HollowStalkerEntity> HOLLOW_STALKER;
	public static EntityType<HaloSentinelEntity> HALO_SENTINEL;

	private ModEntityTypes() {
	}

	public static void register() {
		HOLLOW_STALKER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ModEntityTypeIds.HOLLOW_STALKER,
			EntityType.Builder.of(HollowStalkerEntity::new, MobCategory.MONSTER)
				.sized(0.7F, 2.2F)
				.clientTrackingRange(8)
				.build(ModEntityTypeIds.HOLLOW_STALKER)
		);

		FabricDefaultAttributeRegistry.register(HOLLOW_STALKER, HollowStalkerEntity.createAttributes());

		HALO_SENTINEL = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ModEntityTypeIds.HALO_SENTINEL,
			EntityType.Builder.of(HaloSentinelEntity::new, MobCategory.MONSTER)
				.sized(0.7F, 2.2F)
				.clientTrackingRange(8)
				.fireImmune()
				.build(ModEntityTypeIds.HALO_SENTINEL)
		);
		FabricDefaultAttributeRegistry.register(HALO_SENTINEL, HaloSentinelEntity.createAttributes());
	}
}