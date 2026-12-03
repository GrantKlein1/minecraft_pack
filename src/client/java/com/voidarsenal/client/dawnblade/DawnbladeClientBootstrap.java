package com.voidarsenal.client.dawnblade;

public final class DawnbladeClientBootstrap {
	private static boolean initialized;

	private DawnbladeClientBootstrap() {
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		DawnbladeClientVfx.registerClientEffects();
		DawnbladeAegisDomeRenderer.register();
	}
}