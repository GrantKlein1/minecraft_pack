package com.voidarsenal.network;

import com.voidarsenal.sword.VoidSwordAbilities;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModServerPayloads {
	private ModServerPayloads() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(DashRequestC2SPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> VoidSwordAbilities.tryDash(context.player()));
		});
	}
}