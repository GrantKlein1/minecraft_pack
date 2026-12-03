package com.voidarsenal.client.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.entity.stalker.StalkerSynchedData;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

public final class StalkerLungeVfxTracker {
	private static boolean registered;
	private static final Map<Integer, Integer> LAST_SEQ = new HashMap<>();

	private StalkerLungeVfxTracker() {
	}

	public static void ensureRegistered() {
		if (registered) {
			return;
		}
		registered = true;
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.level == null) {
				return;
			}
			AABB box = client.player.getBoundingBox().inflate(48.0D);
			for (HollowStalkerEntity stalker : client.level.getEntitiesOfClass(HollowStalkerEntity.class, box)) {
				int seq = stalker.getEntityData().get(StalkerSynchedData.LUNGE_VFX_SEQ);
				if (seq <= 0) {
					continue;
				}
				int prev = LAST_SEQ.getOrDefault(stalker.getId(), 0);
				if (prev == seq) {
					continue;
				}
				LAST_SEQ.put(stalker.getId(), seq);
				int targetId = stalker.getEntityData().get(StalkerSynchedData.LUNGE_TARGET_ID);
				if (targetId == client.player.getId()) {
					StalkerScreenShake.trigger(10);
				}
			}
		});
	}

	public static void tick(Minecraft client) {
		// Registered via ClientTickEvents.
	}
}