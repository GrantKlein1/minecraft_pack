package com.voidarsenal.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {
	public static EntityType<HollowStalkerEntity> HOLLOW_STALKER;

	private ModEntityTypes() {
	}

	public static void register() {
		HOLLOW_STALKER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ModEntityTypeIds.HOLLOW_STALKER,
			EntityType.Builder.of(HollowStalkerEntity::new, MobCategory.MONSTER)
				.sized(0.7F, 2.2F)
				.clientTrackingRange(8)
				.lootTable(ModEntityTypeIds.HOLLOW_STALKER_LOOT)
				.build(ModEntityTypeIds.HOLLOW_STALKER)
		);

		FabricDefaultAttributeRegistry.register(HOLLOW_STALKER, HollowStalkerEntity.createAttributes());
	}
}