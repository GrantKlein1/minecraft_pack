package com.voidarsenal.armor;

import com.voidarsenal.network.ArmorVfxS2CPayload;
import com.voidarsenal.network.DashVfxS2CPayload;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class VoidArmorVfx {
	private VoidArmorVfx() {
	}

	public static void broadcastArmorPulse(ServerPlayer player, VoidArmorSets set) {
		broadcastArmorPulse(player, set.materialId());
	}

	public static void broadcastArmorPulse(ServerPlayer player, String materialId) {
		ArmorVfxS2CPayload payload = new ArmorVfxS2CPayload(player.getId(), materialId);
		for (ServerPlayer tracking : PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(tracking, payload);
		}
		ServerPlayNetworking.send(player, payload);
	}

	public static void broadcastDash(ServerPlayer player) {
		DashVfxS2CPayload payload = new DashVfxS2CPayload(player.getId(), player.getX(), player.getY(), player.getZ());
		for (ServerPlayer tracking : PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(tracking, payload);
		}
		ServerPlayNetworking.send(player, payload);
	}
}