package com.voidarsenal.network;

import com.voidarsenal.armor.VoidArmorSets;
import com.voidarsenal.armor.VoidheartDashHandler;
import com.voidarsenal.dawnblade.DawnbladeAbilities;
import com.voidarsenal.sword.VoidSwordAbilities;
import com.voidarsenal.sword.VoidSwordServerBootstrap;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class ModServerPayloads {
	private ModServerPayloads() {
	}

	public static void register() {
		VoidSwordServerBootstrap.init();
		ServerPlayNetworking.registerGlobalReceiver(DashRequestC2SPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				ServerPlayer player = context.player();
				if (DawnbladeAbilities.holdingDawnblade(player)) {
					DawnbladeAbilities.tryAegisFlare(player);
				} else if (VoidSwordAbilities.holdingVoidSword(player)) {
					VoidSwordAbilities.tryDash(player);
				} else if (VoidArmorSets.fullSetWorn(player) == VoidArmorSets.VOIDHEART) {
					VoidheartDashHandler.tryDash(player);
				}
			});
		});
	}
}