package com.voidarsenal.client.sword;

import com.voidarsenal.armor.VoidArmorSets;
import com.voidarsenal.client.ModKeyMappings;
import com.voidarsenal.dawnblade.DawnbladeAbilities;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.network.DashRequestC2SPayload;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class VoidSwordClientInput {
	private VoidSwordClientInput() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				return;
			}
			while (ModKeyMappings.VOID_DASH.consumeClick()) {
				boolean holdingSword = client.player.getMainHandItem().is(ModItems.VOID_SWORD)
					|| client.player.getOffhandItem().is(ModItems.VOID_SWORD);
				boolean holdingDawnblade = DawnbladeAbilities.holdingDawnblade(client.player);
				boolean voidheartSet = VoidArmorSets.fullSetWorn(client.player) == VoidArmorSets.VOIDHEART;
				if (holdingDawnblade || holdingSword || voidheartSet) {
					ClientPlayNetworking.send(new DashRequestC2SPayload());
				}
			}
		});
	}
}