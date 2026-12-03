package com.voidarsenal.client.armor;

import com.voidarsenal.armor.VoidArmorSets;
import com.voidarsenal.client.ModKeyMappings;
import com.voidarsenal.network.DashRequestC2SPayload;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class VoidArmorDashInput {
	private VoidArmorDashInput() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				return;
			}
			while (ModKeyMappings.VOID_DASH.consumeClick()) {
				if (VoidArmorSets.fullSetWorn(client.player) != VoidArmorSets.VOIDHEART) {
					continue;
				}
				ClientPlayNetworking.send(new DashRequestC2SPayload());
			}
		});
	}
}