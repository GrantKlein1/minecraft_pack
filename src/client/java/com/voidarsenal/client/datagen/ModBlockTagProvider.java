package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.tag.ModTags;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;

public class ModBlockTagProvider extends FabricTagProvider.BlockTagProvider {
	public ModBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void configure(HolderLookup.Provider registryLookup) {
		getOrCreateTagBuilder(ModTags.INCORRECT_FOR_VOIDSTEEL_TOOL).addTag(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " block tags";
	}
}