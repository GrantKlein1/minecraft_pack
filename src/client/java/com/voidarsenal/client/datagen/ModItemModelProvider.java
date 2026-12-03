package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.block.ModBlocks;
import com.voidarsenal.item.ModItems;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

public class ModItemModelProvider extends FabricModelProvider {
	public ModItemModelProvider(FabricPackOutput output) {
		super(output);
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
		blockStateModelGenerator.createTrivialCube(ModBlocks.DAWNSTONE_ORE);
	}

	@Override
	public void generateItemModels(ItemModelGenerators itemModelGenerator) {
		itemModelGenerator.generateFlatItem(ModItems.VOID_SWORD, ModelTemplates.FLAT_HANDHELD_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.DAWNBLADE, ModelTemplates.FLAT_HANDHELD_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOID_SHARD, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_INGOT, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_HELMET, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_LEGGINGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_BOOTS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDHEART_CORE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDHEART_HELMET, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDHEART_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDHEART_LEGGINGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDHEART_BOOTS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.HOLLOW_STALKER_SPAWN_EGG, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.HALO_SENTINEL_SPAWN_EGG, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.SUN_SHARD, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.DAWNSTEEL_INGOT, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.DAWNSTEEL_HELMET, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.DAWNSTEEL_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.DAWNSTEEL_LEGGINGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.DAWNSTEEL_BOOTS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.SUNHEART_CORE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.SUNHEART_HELMET, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.SUNHEART_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.SUNHEART_LEGGINGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.SUNHEART_BOOTS, ModelTemplates.FLAT_ITEM);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " item models";
	}
}