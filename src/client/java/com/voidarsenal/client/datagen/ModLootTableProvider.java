package com.voidarsenal.client.datagen;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.block.ModBlocks;
import com.voidarsenal.item.ModItems;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.core.HolderLookup;

public class ModLootTableProvider extends FabricBlockLootSubProvider {
	public ModLootTableProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generate() {
		add(ModBlocks.DAWNSTONE_ORE, block -> createOreDrop(block, ModItems.SUN_SHARD));
	}

	@Override
	public String getName() {
		return VoidArsenalMod.MOD_ID + " block loot";
	}
}