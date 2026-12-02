package com.voidarsenal.item;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public final class ModItemIds {
	public static final ResourceKey<Item> VOID_SWORD = item("void_sword");
	public static final ResourceKey<Item> VOIDSTEEL_INGOT = item("voidsteel_ingot");

	private ModItemIds() {
	}

	private static ResourceKey<Item> item(String path) {
		return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path));
	}
}