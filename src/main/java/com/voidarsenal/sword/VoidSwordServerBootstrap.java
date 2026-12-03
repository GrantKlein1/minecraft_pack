package com.voidarsenal.sword;

public final class VoidSwordServerBootstrap {
	private static boolean initialized;

	private VoidSwordServerBootstrap() {
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		VoidRiftRegistration.ensureRegistered();
	}
}