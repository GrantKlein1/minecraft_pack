package com.voidarsenal.sword;

import com.voidarsenal.item.ModItems;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class VoidSwordAbilities {
	private static final ItemStack COOLDOWN_MARKER = new ItemStack(ModItems.VOID_SWORD);

	public static final int MIN_RIFT_CHARGE_TICKS = 20;
	public static final int TAP_DASH_MAX_TICKS = 8;
	public static final double DASH_SPEED = 1.35D;
	public static final int DASH_COOLDOWN_TICKS = 16;

	private VoidSwordAbilities() {
	}

	public static boolean holdingVoidSword(ServerPlayer player) {
		return player.getMainHandItem().is(ModItems.VOID_SWORD) || player.getOffhandItem().is(ModItems.VOID_SWORD);
	}

	public static void tryDash(ServerPlayer player) {
		VoidSwordServerBootstrap.init();
		if (!holdingVoidSword(player)) {
			return;
		}
		if (player.getCooldowns().isOnCooldown(COOLDOWN_MARKER)) {
			return;
		}
		performDash(player);
	}

	public static void onReleaseUse(ServerPlayer player, int ticksUsing) {
		VoidSwordServerBootstrap.init();
		if (!holdingVoidSword(player)) {
			return;
		}
		if (ticksUsing < TAP_DASH_MAX_TICKS) {
			tryDash(player);
			return;
		}
		if (ticksUsing >= MIN_RIFT_CHARGE_TICKS) {
			spawnRift(player, ticksUsing);
		}
	}

	public static void spawnRift(ServerPlayer player, int chargeTicks) {
		if (player.getCooldowns().isOnCooldown(COOLDOWN_MARKER)) {
			return;
		}
		ServerLevel level = (ServerLevel) player.level();
		Vec3 look = player.getLookAngle();
		Vec3 eye = player.getEyePosition();
		Vec3 center = eye.add(look.scale(2.0D));
		VoidRiftEntity rift = new VoidRiftEntity(level, player, center, look);
		level.addFreshEntity(rift);

		player.getCooldowns().addCooldown(COOLDOWN_MARKER, DASH_COOLDOWN_TICKS + Math.min(chargeTicks, 40));

		ParticleOptions particle = ModParticles.VOID_MOTE;
		level.sendParticles(
			particle,
			center.x,
			center.y,
			center.z,
			ParticleCounts.scaled(24),
			0.8D,
			0.5D,
			0.8D,
			0.05D
		);
		level.playSound(null, player.blockPosition(), ModSounds.VOID_SWORD_PROC, SoundSource.PLAYERS, 1.0F, 0.85F);
	}

	public static void onMeleeHit(LivingEntity target, ServerPlayer attacker) {
		ServerLevel level = (ServerLevel) attacker.level();
		VoidRiftEntity.applyProcEffect(target, attacker);
		VoidSwordNetworking.broadcastProc(level, target.position(), attacker.getId(), target.getId());
	}

	private static void performDash(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		Vec3 look = player.getLookAngle();
		double horiz = Math.sqrt(look.x * look.x + look.z * look.z);
		if (horiz < 1.0E-4D) {
			return;
		}
		Vec3 motion = new Vec3(look.x / horiz * DASH_SPEED, 0.12D, look.z / horiz * DASH_SPEED);
		player.setDeltaMovement(motion);
		player.syncVelocity = true;
		player.fallDistance = 0.0F;

		player.getCooldowns().addCooldown(COOLDOWN_MARKER, DASH_COOLDOWN_TICKS);

		Vec3 pos = player.position();
		level.playSound(null, player.blockPosition(), ModSounds.VOID_DASH, SoundSource.PLAYERS, 1.0F, 1.0F);
		VoidSwordNetworking.broadcastDashVfx(level, pos, player.getId(), pos.x, pos.y, pos.z);

		ParticleOptions particle = ModParticles.VOID_MOTE;
		level.sendParticles(particle, pos.x, pos.y + 0.5D, pos.z, ParticleCounts.scaled(12), 0.25D, 0.25D, 0.25D, 0.08D);
	}
}