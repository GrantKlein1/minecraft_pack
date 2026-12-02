package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItems;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

public class ModItemModelProvider extends FabricModelProvider {
	public ModItemModelProvider(FabricDataOutput output) {
		super(output);
	}

	@Override
	public void generateItemModels(ItemModelGenerators itemModelGenerator) {
		itemModelGenerator.generateFlatItem(ModItems.VOID_SWORD, ModelTemplates.FLAT_HANDHELD_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOID_SHARD, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_INGOT, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_HELMET, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_LEGGINGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerator.generateFlatItem(ModItems.VOIDSTEEL_BOOTS, ModelTemplates.FLAT_ITEM);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " item models";
	}
}