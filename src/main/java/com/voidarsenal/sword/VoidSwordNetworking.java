package com.voidarsenal.sword;

import com.voidarsenal.network.DashVfxS2CPayload;
import com.voidarsenal.network.SwordProcS2CPayload;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class VoidSwordNetworking {
	private static final double BROADCAST_RADIUS = 32.0D;

	private VoidSwordNetworking() {
	}

	public static void broadcastNear(ServerLevel level, Vec3 at, CustomPacketPayload payload) {
		for (ServerPlayer player : PlayerLookup.around(level, at, BROADCAST_RADIUS)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public static void broadcastProc(ServerLevel level, Vec3 at, int attackerId, int targetId) {
		broadcastNear(level, at, new SwordProcS2CPayload(attackerId, targetId));
	}

	public static void broadcastDashVfx(ServerLevel level, Vec3 at, int entityId, double x, double y, double z) {
		broadcastNear(level, at, new DashVfxS2CPayload(entityId, x, y, z));
	}
}