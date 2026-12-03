package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItemIds;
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
		builder(ItemTags.SWORDS).add(ModItemIds.VOID_SWORD);
		builder(ItemTags.SWORDS).add(ModItemIds.DAWNBLADE);
		builder(ModTags.REPAIRS_VOIDSTEEL).add(ModItemIds.VOIDSTEEL_INGOT);
		builder(ModTags.REPAIRS_VOIDHEART).add(ModItemIds.VOIDHEART_CORE);
		builder(ItemTags.HEAD_ARMOR).add(ModItemIds.VOIDSTEEL_HELMET);
		builder(ItemTags.CHEST_ARMOR).add(ModItemIds.VOIDSTEEL_CHESTPLATE);
		builder(ItemTags.LEG_ARMOR).add(ModItemIds.VOIDSTEEL_LEGGINGS);
		builder(ItemTags.FOOT_ARMOR).add(ModItemIds.VOIDSTEEL_BOOTS);
		builder(ItemTags.HEAD_ARMOR).add(ModItemIds.VOIDHEART_HELMET);
		builder(ItemTags.CHEST_ARMOR).add(ModItemIds.VOIDHEART_CHESTPLATE);
		builder(ItemTags.LEG_ARMOR).add(ModItemIds.VOIDHEART_LEGGINGS);
		builder(ItemTags.FOOT_ARMOR).add(ModItemIds.VOIDHEART_BOOTS);
		builder(ModTags.REPAIRS_DAWNSTEEL).add(ModItemIds.DAWNSTEEL_INGOT);
		builder(ModTags.REPAIRS_SUNHEART).add(ModItemIds.SUNHEART_CORE);
		builder(ItemTags.HEAD_ARMOR).add(ModItemIds.DAWNSTEEL_HELMET);
		builder(ItemTags.CHEST_ARMOR).add(ModItemIds.DAWNSTEEL_CHESTPLATE);
		builder(ItemTags.LEG_ARMOR).add(ModItemIds.DAWNSTEEL_LEGGINGS);
		builder(ItemTags.FOOT_ARMOR).add(ModItemIds.DAWNSTEEL_BOOTS);
		builder(ItemTags.HEAD_ARMOR).add(ModItemIds.SUNHEART_HELMET);
		builder(ItemTags.CHEST_ARMOR).add(ModItemIds.SUNHEART_CHESTPLATE);
		builder(ItemTags.LEG_ARMOR).add(ModItemIds.SUNHEART_LEGGINGS);
		builder(ItemTags.FOOT_ARMOR).add(ModItemIds.SUNHEART_BOOTS);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " item tags";
	}
}