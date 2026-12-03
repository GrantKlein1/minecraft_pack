package com.voidarsenal.item;

import com.voidarsenal.tag.ModTags;

import net.minecraft.world.item.ToolMaterial;

public final class ModToolMaterials {
	public static final ToolMaterial VOIDSTEEL = new ToolMaterial(
		ModTags.INCORRECT_FOR_VOIDSTEEL_TOOL,
		1800,
		8.5F,
		3.5F,
		12,
		ModTags.REPAIRS_VOIDSTEEL
	);

	public static final ToolMaterial DAWNSTEEL = new ToolMaterial(
		ModTags.INCORRECT_FOR_DAWNSTEEL_TOOL,
		1900,
		8.5F,
		4.0F,
		12,
		ModTags.REPAIRS_DAWNSTEEL
	);

	private ModToolMaterials() {
	}
}