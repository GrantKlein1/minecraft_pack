package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.network.StalkerVfxS2CPayload;

public final class StalkerLungeVfxTracker {
	private static boolean registered;

	private StalkerLungeVfxTracker() {
	}

	public static void ensureRegistered() {
		if (registered) {
			return;
		}
		registered = true;
	}

	public static void onLungeVfx(StalkerVfxS2CPayload payload) {
		net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
		if (client.player != null && client.player.getId() == payload.targetId()) {
			StalkerScreenShake.trigger(10);
		}
	}
}