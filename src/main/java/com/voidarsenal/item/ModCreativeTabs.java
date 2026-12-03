package com.voidarsenal.item;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.block.ModBlocks;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	public static final ResourceKey<CreativeModeTab> VOID_ARSENAL_TAB_KEY = ResourceKey.create(
		BuiltInRegistries.CREATIVE_MODE_TAB.key(),
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "void_arsenal")
	);

	public static CreativeModeTab VOID_ARSENAL_TAB;

	private ModCreativeTabs() {
	}

	public static void register() {
		VOID_ARSENAL_TAB = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			VOID_ARSENAL_TAB_KEY,
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.voidarsenal"))
				.icon(() -> new ItemStack(ModItems.VOID_SWORD))
				.displayItems((context, entries) -> {
					entries.accept(ModItems.VOID_SWORD);
					entries.accept(ModItems.DAWNBLADE);
					entries.accept(ModItems.VOID_SHARD);
					entries.accept(ModItems.VOIDSTEEL_INGOT);
					entries.accept(ModItems.VOIDSTEEL_HELMET);
					entries.accept(ModItems.VOIDSTEEL_CHESTPLATE);
					entries.accept(ModItems.VOIDSTEEL_LEGGINGS);
					entries.accept(ModItems.VOIDSTEEL_BOOTS);
					entries.accept(ModItems.VOIDHEART_CORE);
					entries.accept(ModItems.VOIDHEART_HELMET);
					entries.accept(ModItems.VOIDHEART_CHESTPLATE);
					entries.accept(ModItems.VOIDHEART_LEGGINGS);
					entries.accept(ModItems.VOIDHEART_BOOTS);
					entries.accept(ModItems.HOLLOW_STALKER_SPAWN_EGG);
					entries.accept(ModItems.HALO_SENTINEL_SPAWN_EGG);
					entries.accept(ModBlocks.DAWNSTONE_ORE);
					entries.accept(ModItems.SUN_SHARD);
					entries.accept(ModItems.DAWNSTEEL_INGOT);
					entries.accept(ModItems.DAWNSTEEL_HELMET);
					entries.accept(ModItems.DAWNSTEEL_CHESTPLATE);
					entries.accept(ModItems.DAWNSTEEL_LEGGINGS);
					entries.accept(ModItems.DAWNSTEEL_BOOTS);
					entries.accept(ModItems.SUNHEART_CORE);
					entries.accept(ModItems.SUNHEART_HELMET);
					entries.accept(ModItems.SUNHEART_CHESTPLATE);
					entries.accept(ModItems.SUNHEART_LEGGINGS);
					entries.accept(ModItems.SUNHEART_BOOTS);
				})
				.build()
		);
	}
}