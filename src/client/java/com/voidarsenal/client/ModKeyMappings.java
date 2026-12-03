package com.voidarsenal.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.voidarsenal.VoidArsenalMod;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

public final class ModKeyMappings {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "main")
	);

	public static final KeyMapping VOID_DASH = KeyMappingHelper.registerKeyMapping(
		new KeyMapping(
			"key.voidarsenal.void_dash",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_R,
			CATEGORY
		)
	);

	public static void register() {
		// KeyMappingHelper runs when the fields above initialize.
	}

	private ModKeyMappings() {
	}
}