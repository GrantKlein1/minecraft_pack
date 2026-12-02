package com.voidarsenal.item;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.Item;

public final class ModItems {
	public static Item VOID_SWORD;
	public static Item VOID_SHARD;
	public static Item VOIDSTEEL_INGOT;
	public static Item VOIDSTEEL_HELMET;
	public static Item VOIDSTEEL_CHESTPLATE;
	public static Item VOIDSTEEL_LEGGINGS;
	public static Item VOIDSTEEL_BOOTS;

	private ModItems() {
	}

	public static void register() {
		VOID_SHARD = register(
			ModItemIds.VOID_SHARD,
			new Item(new Item.Properties().stacksTo(64).setId(ModItemIds.VOID_SHARD))
		);

		VOIDSTEEL_INGOT = register(
			ModItemIds.VOIDSTEEL_INGOT,
			new Item(new Item.Properties().stacksTo(64).setId(ModItemIds.VOIDSTEEL_INGOT))
		);

		Item.Properties swordProps = new Item.Properties()
			.sword(ModToolMaterials.VOIDSTEEL, 3.0F, -2.4F)
			.setId(ModItemIds.VOID_SWORD);
		VOID_SWORD = register(ModItemIds.VOID_SWORD, new VoidSwordItem(swordProps));

		VOIDSTEEL_HELMET = registerArmor(ArmorType.HELMET, ModItemIds.VOIDSTEEL_HELMET);
		VOIDSTEEL_CHESTPLATE = registerArmor(ArmorType.CHESTPLATE, ModItemIds.VOIDSTEEL_CHESTPLATE);
		VOIDSTEEL_LEGGINGS = registerArmor(ArmorType.LEGGINGS, ModItemIds.VOIDSTEEL_LEGGINGS);
		VOIDSTEEL_BOOTS = registerArmor(ArmorType.BOOTS, ModItemIds.VOIDSTEEL_BOOTS);

		ModCreativeTabs.register();
	}

	private static Item registerArmor(ArmorType type, net.minecraft.resources.ResourceKey<Item> key) {
		Item.Properties props = new Item.Properties()
			.humanoidArmor(ModArmorMaterials.VOIDSTEEL, type)
			.durability(type.getDurability(ModArmorMaterials.VOIDSTEEL_BASE_DURABILITY))
			.setId(key);
		return register(key, new Item(props));
	}

	private static Item register(net.minecraft.resources.ResourceKey<Item> key, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}