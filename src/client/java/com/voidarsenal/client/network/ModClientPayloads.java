package com.voidarsenal.client.network;

import com.voidarsenal.client.armor.VoidArmorEmissivePulse;
import com.voidarsenal.client.entity.stalker.StalkerLungeVfxTracker;
import com.voidarsenal.client.sword.VoidSwordClientBootstrap;
import com.voidarsenal.client.sword.VoidSwordClientVfx;
import com.voidarsenal.network.ArmorVfxS2CPayload;
import com.voidarsenal.network.DashVfxS2CPayload;
import com.voidarsenal.network.StalkerVfxS2CPayload;
import com.voidarsenal.network.SwordProcS2CPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ModClientPayloads {
	private ModClientPayloads() {
	}

	public static void register() {
		VoidSwordClientBootstrap.init();
		ClientPlayNetworking.registerGlobalReceiver(StalkerVfxS2CPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> StalkerLungeVfxTracker.onLungeVfx(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(ArmorVfxS2CPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> VoidArmorEmissivePulse.triggerBoost(payload.entityId(), payload.material()));
		});
		ClientPlayNetworking.registerGlobalReceiver(SwordProcS2CPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> VoidSwordClientVfx.swordProc(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(DashVfxS2CPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> VoidSwordClientVfx.dashTrail(payload));
		});
	}
}