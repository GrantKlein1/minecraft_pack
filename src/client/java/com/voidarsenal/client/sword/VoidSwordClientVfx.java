package com.voidarsenal.client.sword;

import com.voidarsenal.network.DashVfxS2CPayload;
import com.voidarsenal.network.SwordProcS2CPayload;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class VoidSwordClientVfx {
	private VoidSwordClientVfx() {
	}

	public static void swordProc(SwordProcS2CPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		Entity attacker = level.getEntity(payload.attackerId());
		Entity target = level.getEntity(payload.targetId());
		if (target != null) {
			Vec3 at = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
			spawnMotes(level, at, 14, 0.35D);
			level.playLocalSound(at.x, at.y, at.z, ModSounds.VOID_SWORD_PROC, SoundSource.PLAYERS, 0.9F, 1.05F, false);
		}
		if (attacker != null) {
			Vec3 at = attacker.position().add(0.0D, attacker.getBbHeight() * 0.5D, 0.0D);
			spawnMotes(level, at, 6, 0.2D);
		}
	}

	public static void dashTrail(DashVfxS2CPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		Entity entity = level.getEntity(payload.entityId());
		if (entity != null) {
			spawnMotes(level, entity.position().add(0.0D, 0.5D, 0.0D), 10, 0.3D);
			level.playLocalSound(
				entity.getX(),
				entity.getY(),
				entity.getZ(),
				ModSounds.VOID_DASH,
				SoundSource.PLAYERS,
				0.8F,
				1.0F,
				false
			);
		} else {
			spawnMotes(level, new Vec3(payload.x(), payload.y(), payload.z()), 10, 0.3D);
		}
	}

	private static void spawnMotes(ClientLevel level, Vec3 at, int count, double spread) {
		var random = level.getRandom();
		for (int i = 0; i < count; i++) {
			double ox = (random.nextDouble() - 0.5D) * spread;
			double oy = (random.nextDouble() - 0.5D) * spread;
			double oz = (random.nextDouble() - 0.5D) * spread;
			level.addParticle(
				ModParticles.VOID_MOTE,
				at.x + ox,
				at.y + oy,
				at.z + oz,
				0.0D,
				0.02D,
				0.0D
			);
		}
	}
}