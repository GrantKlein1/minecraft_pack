package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.tag.ModTags;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;

public class ModItemTagProvider extends FabricTagProvider.ItemTagProvider {
	public ModItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void configure(HolderLookup.Provider registryLookup) {
		getOrCreateTagBuilder(ItemTags.SWORDS).add(ModItems.VOID_SWORD);
		getOrCreateTagBuilder(ModTags.REPAIRS_VOIDSTEEL).add(ModItems.VOIDSTEEL_INGOT);
		getOrCreateTagBuilder(ItemTags.HEAD_ARMOR).add(ModItems.VOIDSTEEL_HELMET);
		getOrCreateTagBuilder(ItemTags.CHEST_ARMOR).add(ModItems.VOIDSTEEL_CHESTPLATE);
		getOrCreateTagBuilder(ItemTags.LEG_ARMOR).add(ModItems.VOIDSTEEL_LEGGINGS);
		getOrCreateTagBuilder(ItemTags.FOOT_ARMOR).add(ModItems.VOIDSTEEL_BOOTS);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " item tags";
	}
}