package com.voidarsenal.client.entity.stalker;

import net.minecraft.client.Minecraft;

public final class StalkerScreenShake {
	private static final float SHAKE_STRENGTH = 0.35F;

	private static int shakeTicks;
	private static boolean registered;

	private StalkerScreenShake() {
	}

	public static void ensureRegistered() {
		if (registered) {
			return;
		}
		registered = true;
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(StalkerScreenShake::tick);
	}

	public static void trigger(int ticks) {
		shakeTicks = Math.max(shakeTicks, ticks);
	}

	public static void tick(Minecraft client) {
		if (shakeTicks <= 0 || client.player == null) {
			return;
		}
		shakeTicks--;
		var random = client.level.getRandom();
		client.player.turn(
			(random.nextFloat() - 0.5F) * SHAKE_STRENGTH,
			(random.nextFloat() - 0.5F) * SHAKE_STRENGTH
		);
	}
}