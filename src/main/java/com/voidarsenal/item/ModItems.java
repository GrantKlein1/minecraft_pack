package com.voidarsenal.item;

import com.voidarsenal.entity.ModEntityTypes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public final class ModItems {
	public static Item VOID_SWORD;
	public static Item DAWNBLADE;
	public static Item VOID_SHARD;
	public static Item VOIDSTEEL_INGOT;
	public static Item VOIDSTEEL_HELMET;
	public static Item VOIDSTEEL_CHESTPLATE;
	public static Item VOIDSTEEL_LEGGINGS;
	public static Item VOIDSTEEL_BOOTS;
	public static Item VOIDHEART_CORE;
	public static Item VOIDHEART_HELMET;
	public static Item VOIDHEART_CHESTPLATE;
	public static Item VOIDHEART_LEGGINGS;
	public static Item VOIDHEART_BOOTS;
	public static Item HOLLOW_STALKER_SPAWN_EGG;
	public static Item HALO_SENTINEL_SPAWN_EGG;

	public static Item SUN_SHARD;
	public static Item DAWNSTEEL_INGOT;
	public static Item DAWNSTEEL_HELMET;
	public static Item DAWNSTEEL_CHESTPLATE;
	public static Item DAWNSTEEL_LEGGINGS;
	public static Item DAWNSTEEL_BOOTS;
	public static Item SUNHEART_CORE;
	public static Item SUNHEART_HELMET;
	public static Item SUNHEART_CHESTPLATE;
	public static Item SUNHEART_LEGGINGS;
	public static Item SUNHEART_BOOTS;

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

		Item.Properties dawnbladeProps = new Item.Properties()
			.sword(ModToolMaterials.DAWNSTEEL, 3.0F, -2.4F)
			.setId(ModItemIds.DAWNBLADE);
		DAWNBLADE = register(ModItemIds.DAWNBLADE, new DawnbladeItem(dawnbladeProps));

		VOIDSTEEL_HELMET = registerArmor(ArmorType.HELMET, ModItemIds.VOIDSTEEL_HELMET);
		VOIDSTEEL_CHESTPLATE = registerArmor(ArmorType.CHESTPLATE, ModItemIds.VOIDSTEEL_CHESTPLATE);
		VOIDSTEEL_LEGGINGS = registerArmor(ArmorType.LEGGINGS, ModItemIds.VOIDSTEEL_LEGGINGS);
		VOIDSTEEL_BOOTS = registerArmor(ArmorType.BOOTS, ModItemIds.VOIDSTEEL_BOOTS);

		VOIDHEART_CORE = register(
			ModItemIds.VOIDHEART_CORE,
			new Item(new Item.Properties().stacksTo(16).fireResistant().setId(ModItemIds.VOIDHEART_CORE))
		);

		VOIDHEART_HELMET = registerVoidheartArmor(ArmorType.HELMET, ModItemIds.VOIDHEART_HELMET);
		VOIDHEART_CHESTPLATE = registerVoidheartArmor(ArmorType.CHESTPLATE, ModItemIds.VOIDHEART_CHESTPLATE);
		VOIDHEART_LEGGINGS = registerVoidheartArmor(ArmorType.LEGGINGS, ModItemIds.VOIDHEART_LEGGINGS);
		VOIDHEART_BOOTS = registerVoidheartArmor(ArmorType.BOOTS, ModItemIds.VOIDHEART_BOOTS);

		HOLLOW_STALKER_SPAWN_EGG = register(
			ModItemIds.HOLLOW_STALKER_SPAWN_EGG,
			new SpawnEggItem(new Item.Properties().spawnEgg(ModEntityTypes.HOLLOW_STALKER).setId(ModItemIds.HOLLOW_STALKER_SPAWN_EGG))
		);

		HALO_SENTINEL_SPAWN_EGG = register(
			ModItemIds.HALO_SENTINEL_SPAWN_EGG,
			new SpawnEggItem(new Item.Properties().spawnEgg(ModEntityTypes.HALO_SENTINEL).setId(ModItemIds.HALO_SENTINEL_SPAWN_EGG))
		);

		SUN_SHARD = register(
			ModItemIds.SUN_SHARD,
			new Item(new Item.Properties().stacksTo(64).setId(ModItemIds.SUN_SHARD))
		);

		DAWNSTEEL_INGOT = register(
			ModItemIds.DAWNSTEEL_INGOT,
			new Item(new Item.Properties().stacksTo(64).setId(ModItemIds.DAWNSTEEL_INGOT))
		);

		DAWNSTEEL_HELMET = registerDawnsteelArmor(ArmorType.HELMET, ModItemIds.DAWNSTEEL_HELMET);
		DAWNSTEEL_CHESTPLATE = registerDawnsteelArmor(ArmorType.CHESTPLATE, ModItemIds.DAWNSTEEL_CHESTPLATE);
		DAWNSTEEL_LEGGINGS = registerDawnsteelArmor(ArmorType.LEGGINGS, ModItemIds.DAWNSTEEL_LEGGINGS);
		DAWNSTEEL_BOOTS = registerDawnsteelArmor(ArmorType.BOOTS, ModItemIds.DAWNSTEEL_BOOTS);

		SUNHEART_CORE = register(
			ModItemIds.SUNHEART_CORE,
			new Item(new Item.Properties().stacksTo(16).fireResistant().setId(ModItemIds.SUNHEART_CORE))
		);

		SUNHEART_HELMET = registerSunheartArmor(ArmorType.HELMET, ModItemIds.SUNHEART_HELMET);
		SUNHEART_CHESTPLATE = registerSunheartArmor(ArmorType.CHESTPLATE, ModItemIds.SUNHEART_CHESTPLATE);
		SUNHEART_LEGGINGS = registerSunheartArmor(ArmorType.LEGGINGS, ModItemIds.SUNHEART_LEGGINGS);
		SUNHEART_BOOTS = registerSunheartArmor(ArmorType.BOOTS, ModItemIds.SUNHEART_BOOTS);

		ModCreativeTabs.register();
	}

	private static Item registerArmor(ArmorType type, net.minecraft.resources.ResourceKey<Item> key) {
		Item.Properties props = new Item.Properties()
			.humanoidArmor(ModArmorMaterials.VOIDSTEEL, type)
			.durability(type.getDurability(ModArmorMaterials.VOIDSTEEL_BASE_DURABILITY))
			.setId(key);
		return register(key, new Item(props));
	}

	private static Item registerDawnsteelArmor(ArmorType type, net.minecraft.resources.ResourceKey<Item> key) {
		Item.Properties props = new Item.Properties()
			.humanoidArmor(ModArmorMaterials.DAWNSTEEL, type)
			.durability(type.getDurability(ModArmorMaterials.DAWNSTEEL_BASE_DURABILITY))
			.setId(key);
		return register(key, new Item(props));
	}

	private static Item registerSunheartArmor(ArmorType type, net.minecraft.resources.ResourceKey<Item> key) {
		Item.Properties props = new Item.Properties()
			.humanoidArmor(ModArmorMaterials.SUNHEART, type)
			.durability(type.getDurability(ModArmorMaterials.SUNHEART_BASE_DURABILITY))
			.fireResistant()
			.setId(key);
		return register(key, new Item(props));
	}

	private static Item registerVoidheartArmor(ArmorType type, net.minecraft.resources.ResourceKey<Item> key) {
		Item.Properties props = new Item.Properties()
			.humanoidArmor(ModArmorMaterials.VOIDHEART, type)
			.durability(type.getDurability(ModArmorMaterials.VOIDHEART_BASE_DURABILITY))
			.fireResistant()
			.setId(key);
		return register(key, new Item(props));
	}

	private static Item register(net.minecraft.resources.ResourceKey<Item> key, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}