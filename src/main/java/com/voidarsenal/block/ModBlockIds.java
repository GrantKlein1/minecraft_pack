package com.voidarsenal.block;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

public final class ModBlockIds {
	public static final ResourceKey<Block> DAWNSTONE_ORE = block("dawnstone_ore");

	private ModBlockIds() {
	}

	private static ResourceKey<Block> block(String path) {
		return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path));
	}
}