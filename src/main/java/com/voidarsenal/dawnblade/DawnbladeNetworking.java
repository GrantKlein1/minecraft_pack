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
	private DawnbladeNetworking() {
	}

	public static void broadcastSunburst(ServerLevel level, Vec3 at, int playerId) {
		SunburstVfxS2CPayload payload = new SunburstVfxS2CPayload(at.x, at.y, at.z, playerId);
		for (ServerPlayer viewer : PlayerLookup.tracking(level, at)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}

	public static void broadcastAegis(ServerLevel level, ServerPlayer player) {
		Vec3 pos = player.position();
		AegisVfxS2CPayload payload = new AegisVfxS2CPayload(player.getId(), pos.x, pos.y, pos.z);
		ServerPlayNetworking.send(player, payload);
		for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
			if (viewer != player) {
				ServerPlayNetworking.send(viewer, payload);
			}
		}
	}

	public static void broadcastRadianceProc(ServerLevel level, LivingEntity target, int attackerId) {
		Vec3 at = target.position();
		RadianceProcS2CPayload payload = new RadianceProcS2CPayload(at.x, at.y, at.z, attackerId, target.getId());
		for (ServerPlayer viewer : PlayerLookup.tracking(level, at)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}
}