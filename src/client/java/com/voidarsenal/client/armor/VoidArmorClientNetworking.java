package com.voidarsenal.client.armor;

import com.voidarsenal.network.ArmorVfxS2CPayload;
import com.voidarsenal.network.DashVfxS2CPayload;
import com.voidarsenal.network.StalkerVfxS2CPayload;
import com.voidarsenal.network.SwordProcS2CPayload;
import com.voidarsenal.particle.ModParticles;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Armor-effect client payloads. Replaces {@code ModClientPayloads#register()} so PR A registration classes stay untouched.
 */
public final class VoidArmorClientNetworking {
	private VoidArmorClientNetworking() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(StalkerVfxS2CPayload.TYPE, (payload, context) -> {
			// Stalker VFX is implemented in a follow-up PR.
		});
		ClientPlayNetworking.registerGlobalReceiver(SwordProcS2CPayload.TYPE, (payload, context) -> {
			// Sword proc VFX is implemented in a follow-up PR.
		});
		ClientPlayNetworking.registerGlobalReceiver(ArmorVfxS2CPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> VoidArmorEmissivePulse.triggerBoost(payload.entityId(), payload.material()));
		});
		ClientPlayNetworking.registerGlobalReceiver(DashVfxS2CPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> spawnDashTrail(payload.x(), payload.y(), payload.z()));
		});
	}

	private static void spawnDashTrail(double x, double y, double z) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}
		for (int i = 0; i < 8; i++) {
			Vec3 offset = client.level.random.triangle(0.0, 0.25);
			client.level.addParticle(
				ModParticles.VOID_MOTE,
				x + offset.x,
				y + 0.5 + offset.y,
				z + offset.z,
				offset.x * 0.1,
				offset.y * 0.05,
				offset.z * 0.1
			);
		}
	}
}