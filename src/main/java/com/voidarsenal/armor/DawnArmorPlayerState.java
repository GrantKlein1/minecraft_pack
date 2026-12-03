package com.voidarsenal.armor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;

public final class DawnArmorPlayerState {
	private static final Map<UUID, Long> LAST_FLASH_TICK = new ConcurrentHashMap<>();

	private DawnArmorPlayerState() {
	}

	public static long lastFlashTick(ServerPlayer player) {
		return LAST_FLASH_TICK.getOrDefault(player.getUUID(), 0L);
	}

	public static void setLastFlashTick(ServerPlayer player, long tick) {
		LAST_FLASH_TICK.put(player.getUUID(), tick);
	}

	public static void clear(ServerPlayer player) {
		LAST_FLASH_TICK.remove(player.getUUID());
	}
}