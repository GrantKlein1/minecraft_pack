package com.voidarsenal.armor;

import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.sound.ModSounds;

import com.voidarsenal.network.DashRequestC2SPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class VoidheartDashHandler {
	private static final int COOLDOWN_TICKS = 20;
	private static final double DASH_IMPULSE = 2.0;

	private VoidheartDashHandler() {
	}

	public static void handle(DashRequestC2SPayload payload, ServerPlayNetworking.Context context) {
		context.server().execute(() -> {
			ServerPlayer player = context.player();
			if (VoidArmorSets.fullSetWorn(player) != VoidArmorSets.VOIDHEART) {
				return;
			}

			long gameTime = player.level().getGameTime();
			if (gameTime - VoidArmorPlayerState.lastDashTick(player) < COOLDOWN_TICKS) {
				return;
			}
			VoidArmorPlayerState.setLastDashTick(player, gameTime);

			Vec3 look = player.getLookAngle().normalize();
			player.push(look.x * DASH_IMPULSE, Math.max(look.y * DASH_IMPULSE, 0.15), look.z * DASH_IMPULSE);
			player.resetFallDistance();

			ServerLevel level = (ServerLevel) player.level();
			level.playSound(null, player, ModSounds.VOID_DASH, SoundSource.PLAYERS, 0.9F, 1.0F);
			level.sendParticles(
				ModParticles.VOID_MOTE,
				player.getX(),
				player.getY() + player.getBbHeight() * 0.5,
				player.getZ(),
				16,
				0.2,
				0.2,
				0.2,
				0.05
			);
			VoidArmorVfx.broadcastDash(player);
		});
	}
}