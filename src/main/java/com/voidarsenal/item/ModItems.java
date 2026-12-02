package com.voidarsenal.item;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

public final class ModItems {
	public static Item VOID_SWORD;
	public static Item VOIDSTEEL_INGOT;

	private ModItems() {
	}

	public static void register() {
		VOIDSTEEL_INGOT = register(
			ModItemIds.VOIDSTEEL_INGOT,
			new Item(new Item.Properties().setId(ModItemIds.VOIDSTEEL_INGOT))
		);

		Item.Properties swordProps = new Item.Properties()
			.sword(ModToolMaterials.VOIDSTEEL, 3.0F, -2.4F)
			.setId(ModItemIds.VOID_SWORD);
		VOID_SWORD = register(ModItemIds.VOID_SWORD, new VoidSwordItem(swordProps));
	}

	private static Item register(net.minecraft.resources.ResourceKey<Item> key, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}