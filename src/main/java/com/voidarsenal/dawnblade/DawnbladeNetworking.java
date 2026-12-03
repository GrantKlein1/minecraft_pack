package com.voidarsenal.dawnblade;

import com.voidarsenal.network.AegisVfxS2CPayload;
import com.voidarsenal.network.RadianceProcS2CPayload;
import com.voidarsenal.network.SunburstVfxS2CPayload;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class DawnbladeNetworking {
	private static final double BROADCAST_RADIUS = 32.0D;

	private DawnbladeNetworking() {
	}

	public static void broadcastSunburst(ServerLevel level, Vec3 at, int playerId) {
		SunburstVfxS2CPayload payload = new SunburstVfxS2CPayload(at.x, at.y, at.z, playerId);
		for (ServerPlayer viewer : PlayerLookup.around(level, at, BROADCAST_RADIUS)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}

	public static void broadcastAegis(ServerLevel level, ServerPlayer player) {
		Vec3 pos = player.position();
		AegisVfxS2CPayload payload = new AegisVfxS2CPayload(player.getId(), pos.x, pos.y, pos.z);
		for (ServerPlayer viewer : PlayerLookup.around(level, pos, BROADCAST_RADIUS)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}

	public static void broadcastRadianceProc(ServerLevel level, LivingEntity target, int attackerId) {
		Vec3 at = target.position();
		RadianceProcS2CPayload payload = new RadianceProcS2CPayload(at.x, at.y, at.z, attackerId, target.getId());
		for (ServerPlayer viewer : PlayerLookup.around(level, at, BROADCAST_RADIUS)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}
}