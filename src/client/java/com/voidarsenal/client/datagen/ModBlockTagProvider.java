package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.block.ModBlockIds;
import com.voidarsenal.tag.ModTags;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;

public class ModBlockTagProvider extends FabricTagsProvider.BlockTagsProvider {
	public ModBlockTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected void addTags(HolderLookup.Provider registryLookup) {
		builder(ModTags.INCORRECT_FOR_VOIDSTEEL_TOOL).addOptionalTag(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
		builder(ModTags.INCORRECT_FOR_DAWNSTEEL_TOOL).addOptionalTag(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
		builder(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlockIds.DAWNSTONE_ORE);
		builder(BlockTags.NEEDS_IRON_TOOL).add(ModBlockIds.DAWNSTONE_ORE);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " block tags";
	}
}