package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.network.StalkerVfxS2CPayload;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.sound.ModSounds;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class StalkerNetworkEffects {
	private StalkerNetworkEffects() {
	}

	public static void playLungeVfx(HollowStalkerEntity stalker, LivingEntity target) {
		if (!(stalker.level() instanceof ServerLevel level)) {
			return;
		}
		stalker.getEntityData().set(StalkerSynchedData.LUNGING, true);
		stalker.getEntityData().set(StalkerSynchedData.LUNGE_TARGET_ID, target.getId());
		int seq = stalker.getEntityData().get(StalkerSynchedData.LUNGE_VFX_SEQ) + 1;
		stalker.getEntityData().set(StalkerSynchedData.LUNGE_VFX_SEQ, seq);
		level.playSound(
			null,
			stalker.blockPosition(),
			ModSounds.HOLLOW_STALKER_ATTACK,
			SoundSource.HOSTILE,
			1.0F,
			0.85F + stalker.getRandom().nextFloat() * 0.3F
		);
		StalkerVfxS2CPayload payload = new StalkerVfxS2CPayload(stalker.getId());
		for (ServerPlayer player : PlayerLookup.tracking(stalker)) {
			ServerPlayNetworking.send(player, payload);
		}
		if (target instanceof ServerPlayer targetPlayer) {
			ServerPlayNetworking.send(targetPlayer, payload);
		}
	}

	public static void spawnVoidCrumble(HollowStalkerEntity stalker, ServerLevel level, int count) {
		Vec3 pos = stalker.position();
		level.sendParticles(
			ModParticles.VOID_MOTE,
			pos.x,
			pos.y + stalker.getBbHeight() * 0.5D,
			pos.z,
			count,
			stalker.getBbWidth() * 0.6D,
			stalker.getBbHeight() * 0.4D,
			stalker.getBbWidth() * 0.6D,
			0.04D
		);
	}
}