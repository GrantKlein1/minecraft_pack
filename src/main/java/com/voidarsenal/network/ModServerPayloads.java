package com.voidarsenal.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModServerPayloads {
	private ModServerPayloads() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(DashRequestC2SPayload.TYPE, (payload, context) -> {
			// Effect logic arrives in a later PR.
		});
	}
}