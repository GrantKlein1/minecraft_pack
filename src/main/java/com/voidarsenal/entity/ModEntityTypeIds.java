package com.voidarsenal.entity;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootTable;

public final class ModEntityTypeIds {
	public static final ResourceKey<EntityType<?>> HOLLOW_STALKER = entity("hollow_stalker");
	public static final ResourceKey<EntityType<?>> HALO_SENTINEL = entity("halo_sentinel");
	public static final ResourceKey<EntityType<?>> VOID_RIFT = entity("void_rift");
	public static final ResourceKey<LootTable> HOLLOW_STALKER_LOOT = lootTable("entities/hollow_stalker");
	public static final ResourceKey<LootTable> HALO_SENTINEL_LOOT = lootTable("entities/halo_sentinel");

	private ModEntityTypeIds() {
	}

	private static ResourceKey<EntityType<?>> entity(String path) {
		return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path));
	}

	private static ResourceKey<LootTable> lootTable(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path));
	}
}