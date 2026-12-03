package com.voidarsenal.armor;

import com.voidarsenal.network.DashRequestC2SPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Armor-effect networking. Replaces {@code ModServerPayloads#register()} so PR A registration classes stay untouched.
 */
public final class VoidArmorServerNetworking {
	private VoidArmorServerNetworking() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(DashRequestC2SPayload.TYPE, VoidheartDashHandler::handle);
	}
}