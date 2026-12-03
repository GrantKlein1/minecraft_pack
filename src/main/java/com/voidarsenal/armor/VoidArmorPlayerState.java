package com.voidarsenal.armor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;

public final class VoidArmorPlayerState {
	private static final Map<UUID, Long> LAST_ABSORPTION_TICK = new ConcurrentHashMap<>();

	private VoidArmorPlayerState() {
	}

	public static long lastAbsorptionTick(ServerPlayer player) {
		return LAST_ABSORPTION_TICK.getOrDefault(player.getUUID(), 0L);
	}

	public static void setLastAbsorptionTick(ServerPlayer player, long tick) {
		LAST_ABSORPTION_TICK.put(player.getUUID(), tick);
	}

	private static final Map<UUID, Long> LAST_DASH_TICK = new ConcurrentHashMap<>();

	public static long lastDashTick(ServerPlayer player) {
		return LAST_DASH_TICK.getOrDefault(player.getUUID(), 0L);
	}

	public static void setLastDashTick(ServerPlayer player, long tick) {
		LAST_DASH_TICK.put(player.getUUID(), tick);
	}

	public static void clear(ServerPlayer player) {
		LAST_ABSORPTION_TICK.remove(player.getUUID());
		LAST_DASH_TICK.remove(player.getUUID());
	}
}