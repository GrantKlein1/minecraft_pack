package com.voidarsenal.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;

@SuppressWarnings("UnstableApiUsage")
public final class VoidArsenalClientMixinGameTest implements FabricClientGameTest {
	public static final String TITLE_SCREEN_MARKER = "voidarsenal: client gametest reached title screen";
	private static final Logger LOGGER = LoggerFactory.getLogger(VoidArsenalClientMixinGameTest.class);

	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(TitleScreen.class);
		LOGGER.info(TITLE_SCREEN_MARKER);
		MixinEnvironment.getCurrentEnvironment().audit();
	}
}