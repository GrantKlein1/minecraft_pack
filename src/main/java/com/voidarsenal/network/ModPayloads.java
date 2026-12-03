package com.voidarsenal.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ModPayloads {
	private ModPayloads() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(DashRequestC2SPayload.TYPE, DashRequestC2SPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StalkerVfxS2CPayload.TYPE, StalkerVfxS2CPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArmorVfxS2CPayload.TYPE, ArmorVfxS2CPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SwordProcS2CPayload.TYPE, SwordProcS2CPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DashVfxS2CPayload.TYPE, DashVfxS2CPayload.CODEC);
	}
}