package com.voidarsenal.dawnblade;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class DawnbladeServerBootstrap {
	private static boolean initialized;

	private DawnbladeServerBootstrap() {
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		ServerTickEvents.END_SERVER_TICK.register(DawnbladeServerBootstrap::onEndTick);
	}

	private static void onEndTick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (DawnbladePlayerState.isAegisActive(player)) {
				DawnbladeAbilities.tickAegis(player);
			}
		}
	}
}