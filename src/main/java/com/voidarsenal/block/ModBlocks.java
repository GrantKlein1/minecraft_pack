package com.voidarsenal.block;

import com.voidarsenal.item.ModItemIds;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	public static Block DAWNSTONE_ORE;

	private ModBlocks() {
	}

	public static void register() {
		DAWNSTONE_ORE = registerBlock(
			ModBlockIds.DAWNSTONE_ORE,
			new Block(
				BlockBehaviour.Properties.of()
					.mapColor(MapColor.GOLD)
					.strength(3.0F, 3.0F)
					.requiresCorrectToolForDrops()
					.sound(SoundType.STONE)
					.pushReaction(PushReaction.DESTROY)
			)
		);
		registerBlockItem(ModBlockIds.DAWNSTONE_ORE, ModItemIds.DAWNSTONE_ORE, DAWNSTONE_ORE);
	}

	private static Block registerBlock(net.minecraft.resources.ResourceKey<Block> key, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	private static void registerBlockItem(
		net.minecraft.resources.ResourceKey<Block> blockKey,
		net.minecraft.resources.ResourceKey<Item> itemKey,
		Block block
	) {
		Item blockItem = new BlockItem(block, new Item.Properties().setId(itemKey));
		Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem);
	}
}