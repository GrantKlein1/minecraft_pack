package com.voidarsenal.client.sword;

public final class VoidSwordClientBootstrap {
	private static boolean initialized;

	private VoidSwordClientBootstrap() {
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		VoidSwordClientInput.register();
		VoidSwordClientVfx.registerClientEffects();
	}
}