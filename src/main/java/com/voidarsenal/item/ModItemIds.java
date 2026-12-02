package com.voidarsenal.item;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public final class ModItemIds {
	public static final ResourceKey<Item> VOID_SWORD = item("void_sword");
	public static final ResourceKey<Item> VOID_SHARD = item("void_shard");
	public static final ResourceKey<Item> VOIDSTEEL_INGOT = item("voidsteel_ingot");
	public static final ResourceKey<Item> VOIDSTEEL_HELMET = item("voidsteel_helmet");
	public static final ResourceKey<Item> VOIDSTEEL_CHESTPLATE = item("voidsteel_chestplate");
	public static final ResourceKey<Item> VOIDSTEEL_LEGGINGS = item("voidsteel_leggings");
	public static final ResourceKey<Item> VOIDSTEEL_BOOTS = item("voidsteel_boots");
	public static final ResourceKey<Item> VOIDHEART_CORE = item("voidheart_core");
	public static final ResourceKey<Item> VOIDHEART_HELMET = item("voidheart_helmet");
	public static final ResourceKey<Item> VOIDHEART_CHESTPLATE = item("voidheart_chestplate");
	public static final ResourceKey<Item> VOIDHEART_LEGGINGS = item("voidheart_leggings");
	public static final ResourceKey<Item> VOIDHEART_BOOTS = item("voidheart_boots");
	public static final ResourceKey<Item> HOLLOW_STALKER_SPAWN_EGG = item("hollow_stalker_spawn_egg");

	private ModItemIds() {
	}

	private static ResourceKey<Item> item(String path) {
		return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path));
	}
}