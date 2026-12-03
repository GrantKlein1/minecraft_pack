package com.voidarsenal.armor;

import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class VoidArmorEffects {
	private static final int AMBIENT_PARTICLE_INTERVAL = 12;
	private static final int ABSORPTION_COOLDOWN_TICKS = 20 * 60;
	private static final int ABSORPTION_DURATION = 12 * 20;
	private static final int ABSORPTION_AMPLIFIER = 3;
	private static final double VOID_FALL_GRAVITY_SCALE = 0.45;
	private static final double KNOCKBACK_BURST_STRENGTH = 1.25;

	private VoidArmorEffects() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tickPlayer(player);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register(VoidArmorEffects::afterDamage);
	}

	private static void tickPlayer(ServerPlayer player) {
		VoidArmorSets set = VoidArmorSets.fullSetWorn(player);
		if (set == null) {
			VoidArmorPlayerState.clear(player);
			return;
		}

		if (set == VoidArmorSets.VOIDSTEEL) {
			tickVoidsteel(player);
		} else {
			tickVoidheart(player);
		}

		tickSharedAmbient(player, set);
	}

	private static void tickVoidsteel(ServerPlayer player) {
		if (player.getY() < 0.0) {
			player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 12, 0, true, false, true));
			if (!player.onGround() && !player.isCreative() && !player.isSpectator()) {
				Vec3 motion = player.getDeltaMovement();
				if (motion.y < 0.0) {
					player.setDeltaMovement(motion.x, motion.y * VOID_FALL_GRAVITY_SCALE, motion.z);
					player.fallDistance *= 0.5F;
				}
			}
		}
	}

	private static void tickVoidheart(ServerPlayer player) {
		long gameTime = player.level().getGameTime();
		long last = VoidArmorPlayerState.lastAbsorptionTick(player);
		if (gameTime - last >= ABSORPTION_COOLDOWN_TICKS) {
			player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ABSORPTION_DURATION, ABSORPTION_AMPLIFIER, true, false, true));
			VoidArmorPlayerState.setLastAbsorptionTick(player, gameTime);
			VoidArmorVfx.broadcastArmorPulse(player, VoidArmorSets.VOIDHEART);
		}
	}

	private static void tickSharedAmbient(ServerPlayer player, VoidArmorSets set) {
		long tick = player.level().getGameTime();
		if (tick % AMBIENT_PARTICLE_INTERVAL != 0) {
			return;
		}

		ServerLevel level = (ServerLevel) player.level();
		double x = player.getX();
		double y = player.getY() + player.getBbHeight() * 0.5;
		double z = player.getZ();
		level.sendParticles(ModParticles.VOID_MOTE, x, y, z, ParticleCounts.scaled(2), 0.35, 0.45, 0.35, 0.01);

		if (tick % (AMBIENT_PARTICLE_INTERVAL * 3L) == 0) {
			level.playSound(null, x, y, z, set == VoidArmorSets.VOIDSTEEL ? ModSounds.VOIDSTEEL_EFFECT : ModSounds.VOIDHEART_EFFECT, SoundSource.PLAYERS, 0.35F, 1.0F);
		}
	}

	private static void afterDamage(
		LivingEntity entity,
		net.minecraft.world.damagesource.DamageSource source,
		float amount,
		float originalAmount,
		boolean blocked
	) {
		if (!(entity instanceof ServerPlayer player) || amount <= 0.0F || blocked) {
			return;
		}

		VoidArmorSets set = VoidArmorSets.fullSetWorn(player);
		if (set == null) {
			return;
		}

		LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
		if (attacker != null && attacker != player) {
			Vec3 away = player.position().subtract(attacker.position());
			if (away.lengthSqr() > 1.0E-4) {
				away = away.normalize();
				attacker.push(away.x * KNOCKBACK_BURST_STRENGTH, 0.35, away.z * KNOCKBACK_BURST_STRENGTH);
			}
		}

		ServerLevel level = (ServerLevel) player.level();
		VoidArmorVfx.broadcastArmorPulse(player, set);
		level.sendParticles(ModParticles.VOID_MOTE, player.getX(), player.getY() + 1.0, player.getZ(), ParticleCounts.scaled(10), 0.45, 0.55, 0.45, 0.04);
		level.playSound(
			null,
			player.getX(),
			player.getY(),
			player.getZ(),
			set == VoidArmorSets.VOIDSTEEL ? ModSounds.VOIDSTEEL_EFFECT : ModSounds.VOIDHEART_EFFECT,
			SoundSource.PLAYERS,
			0.75F,
			1.0F
		);
	}
}