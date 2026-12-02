package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.tag.ModTags;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;

public class ModItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
	public ModItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected void addTags(HolderLookup.Provider registryLookup) {
		builder(ItemTags.SWORDS).add(ModItems.VOID_SWORD);
		builder(ModTags.REPAIRS_VOIDSTEEL).add(ModItems.VOIDSTEEL_INGOT);
		builder(ItemTags.HEAD_ARMOR).add(ModItems.VOIDSTEEL_HELMET);
		builder(ItemTags.CHEST_ARMOR).add(ModItems.VOIDSTEEL_CHESTPLATE);
		builder(ItemTags.LEG_ARMOR).add(ModItems.VOIDSTEEL_LEGGINGS);
		builder(ItemTags.FOOT_ARMOR).add(ModItems.VOIDSTEEL_BOOTS);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " item tags";
	}
}