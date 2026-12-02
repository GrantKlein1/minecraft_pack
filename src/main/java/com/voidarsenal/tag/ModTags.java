package com.voidarsenal.tag;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
	public static final TagKey<Block> INCORRECT_FOR_VOIDSTEEL_TOOL = blockTag("incorrect_for_voidsteel_tool");
	public static final TagKey<Item> REPAIRS_VOIDSTEEL = itemTag("repairs_voidsteel");
	public static final TagKey<Item> REPAIRS_VOIDHEART = itemTag("repairs_voidheart");

	private ModTags() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, path);
	}

	private static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, id(path));
	}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, id(path));
	}
}