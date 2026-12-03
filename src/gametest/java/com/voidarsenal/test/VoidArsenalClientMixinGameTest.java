package com.voidarsenal.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

import org.spongepowered.asm.mixin.MixinEnvironment;

public final class VoidArsenalClientMixinGameTest implements FabricClientGameTest {
	private static final int TITLE_SCREEN_TIMEOUT_TICKS = 600;

	@Override
	public void runTest(ClientGameTestContext context) {
		boolean onTitleScreen = false;
		for (int tick = 0; tick < TITLE_SCREEN_TIMEOUT_TICKS; tick++) {
			if (context.computeOnClient(client -> client.screen) instanceof TitleScreen) {
				onTitleScreen = true;
				break;
			}
			context.waitTick();
		}

		if (!onTitleScreen) {
			throw new AssertionError("Client did not reach the title screen within " + TITLE_SCREEN_TIMEOUT_TICKS + " ticks");
		}

		MixinEnvironment.getCurrentEnvironment().audit();
	}
}