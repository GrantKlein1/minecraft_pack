package com.voidarsenal.dawnblade;

import com.voidarsenal.effect.ModMobEffects;
import com.voidarsenal.entity.HollowStalkerEntity;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.sound.ModSounds;
import com.voidarsenal.sword.VoidRiftEntity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class DawnbladeAbilities {
	public static final int SUNBURST_MIN_CHARGE_TICKS = 20;
	public static final int SUNBURST_COOLDOWN_TICKS = 8 * 20;
	public static final int AEGIS_DURATION_TICKS = 3 * 20;
	public static final double AEGIS_RADIUS_BLOCKS = 4.5D;
	public static final int AEGIS_COOLDOWN_TICKS = 15 * 20;
	public static final int RADIANT_HEAL_COOLDOWN_TICKS = 40;

	private DawnbladeAbilities() {
	}

	public static boolean holdingDawnblade(Player player) {
		return player.getMainHandItem().is(ModItems.DAWNBLADE) || player.getOffhandItem().is(ModItems.DAWNBLADE);
	}

	public static void onReleaseUse(ServerPlayer player, int ticksUsing) {
		DawnbladeServerBootstrap.init();
		if (!holdingDawnblade(player)) {
			return;
		}
		if (ticksUsing >= SUNBURST_MIN_CHARGE_TICKS) {
			performSunburst(player);
		}
	}

	public static void tryAegisFlare(ServerPlayer player) {
		DawnbladeServerBootstrap.init();
		if (!holdingDawnblade(player)) {
			return;
		}
		if (DawnbladePlayerState.isAegisAbilityOnCooldown(player)) {
			return;
		}
		DawnbladePlayerState.activateAegis(player, AEGIS_DURATION_TICKS);
		DawnbladePlayerState.startAegisAbilityCooldown(player, AEGIS_COOLDOWN_TICKS);
		ServerLevel level = (ServerLevel) player.level();
		level.playSound(null, player.blockPosition(), ModSounds.DAWNBLADE_AEGIS, SoundSource.PLAYERS, 1.0F, 1.0F);
		spawnAegisBurst(level, player);
		DawnbladeNetworking.broadcastAegis(level, player);
	}

	public static void onMeleeHit(ItemStack stack, LivingEntity target, ServerPlayer attacker) {
		ServerLevel level = (ServerLevel) attacker.level();
		if (ModMobEffects.hasRadiance(target)) {
			float extra = (float) attacker.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.2F;
			if (extra > 0.01F) {
				target.hurtServer(level, level.damageSources().playerAttack(attacker), extra);
			}
			if (DawnbladePlayerState.tryRadiantHeal(attacker, RADIANT_HEAL_COOLDOWN_TICKS)) {
				attacker.heal(1.0F);
			}
		}
		if (target instanceof HollowStalkerEntity stalker) {
			float extra = (float) attacker.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
			if (extra > 0.01F) {
				stalker.hurtServer(level, level.damageSources().playerAttack(attacker), extra);
			}
		} else if (isUndead(target)) {
			target.hurtServer(level, level.damageSources().playerAttack(attacker), 4.0F);
		}
		DawnbladeNetworking.broadcastRadianceProc(level, target, attacker.getId());
	}

	public static boolean isUndead(LivingEntity entity) {
		if (entity instanceof Enemy) {
			return true;
		}
		return entity.isInvertedHealAndHarm();
	}

	public static void tickAegis(ServerPlayer player) {
		if (!DawnbladePlayerState.isAegisActive(player)) {
			return;
		}
		ServerLevel level = (ServerLevel) player.level();
		Vec3 center = player.position();
		double radius = AEGIS_RADIUS_BLOCKS;
		AABB box = AABB.ofSize(center, radius * 2, radius * 2, radius * 2);
		for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, box, p -> p.isAlive())) {
			if (projectile.position().distanceTo(center) <= radius + 0.5D) {
				projectile.discard();
			}
		}
		for (Mob mob : level.getEntitiesOfClass(Mob.class, box, LivingEntity::isAlive)) {
			if (mob.position().distanceTo(center) > radius) {
				continue;
			}
			Vec3 away = mob.position().subtract(center).normalize().scale(0.85D);
			mob.push(away.x, 0.35D, away.z);
		}
		if (player.tickCount % 5 == 0) {
			level.sendParticles(
				ParticleTypes.END_ROD,
				center.x,
				center.y + 1.0D,
				center.z,
				ParticleCounts.scaled(8),
				0.6D,
				0.4D,
				0.6D,
				0.02D
			);
		}
	}

	private static void performSunburst(ServerPlayer player) {
		if (DawnbladePlayerState.isSunburstOnCooldown(player)) {
			return;
		}
		ServerLevel level = (ServerLevel) player.level();
		HitResult hit = player.pick(32.0D, 1.0F, false);
		Vec3 target = hit.getLocation();
		spawnSunburstPillar(level, target);
		affectSunburstArea(level, player, target);
		DawnbladePlayerState.startSunburstCooldown(player, SUNBURST_COOLDOWN_TICKS);
		level.playSound(null, player.blockPosition(), ModSounds.DAWNBLADE_SUNBURST, SoundSource.PLAYERS, 1.0F, 0.95F);
		DawnbladeNetworking.broadcastSunburst(level, target, player.getId());
	}

	private static void spawnSunburstPillar(ServerLevel level, Vec3 base) {
		int pillarSteps = 8;
		for (int y = 0; y < pillarSteps; y++) {
			double yy = base.y + y;
			level.sendParticles(ParticleTypes.END_ROD, base.x, yy, base.z, ParticleCounts.scaled(2), 0.05D, 0.05D, 0.05D, 0.0D);
			if (y % 4 == 0) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, base.x, yy, base.z, ParticleCounts.scaled(2), 0.02D, 0.15D, 0.02D, 0.01D);
			}
			level.sendParticles(ParticleTypes.FLAME, base.x, yy, base.z, ParticleCounts.scaled(1), 0.15D, 0.15D, 0.15D, 0.01D);
		}
	}

	private static void affectSunburstArea(ServerLevel level, ServerPlayer source, Vec3 center) {
		double knockRadius = 4.0D;
		double damageRadius = 5.0D;
		var fireDamage = level.damageSources().onFire();
		AABB damageBox = AABB.ofSize(center, damageRadius * 2, damageRadius * 2, damageRadius * 2);
		for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, damageBox, Entity::isAlive)) {
			if (living == source) {
				continue;
			}
			if (living.position().distanceTo(center) > damageRadius) {
				continue;
			}
			living.hurtServer(level, fireDamage, 8.0F);
			living.setRemainingFireTicks(160);
		}
		AABB box = AABB.ofSize(center, knockRadius * 2, knockRadius * 2, knockRadius * 2);
		for (VoidRiftEntity rift : level.getEntitiesOfClass(VoidRiftEntity.class, box, Entity::isAlive)) {
			if (rift.position().distanceTo(center) <= knockRadius) {
				rift.discard();
				level.sendParticles(
					ParticleTypes.ELECTRIC_SPARK,
					rift.getX(),
					rift.getY() + 0.5D,
					rift.getZ(),
					ParticleCounts.scaled(12),
					0.3D,
					0.3D,
					0.3D,
					0.04D
				);
				level.sendParticles(ParticleTypes.END_ROD, rift.getX(), rift.getY() + 0.5D, rift.getZ(), ParticleCounts.scaled(8), 0.2D, 0.2D, 0.2D, 0.02D);
			}
		}
		for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box, Entity::isAlive)) {
			if (living == source) {
				continue;
			}
			if (living.position().distanceTo(center) > knockRadius) {
				continue;
			}
			Vec3 away = living.position().subtract(center).normalize().scale(1.1D);
			living.push(away.x, 0.45D, away.z);
		}
		double revealRadius = 8.0D;
		AABB reveal = AABB.ofSize(center, revealRadius * 2, revealRadius * 2, revealRadius * 2);
		for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, reveal, Entity::isAlive)) {
			if (!living.isInvisible()) {
				continue;
			}
			if (living.position().distanceTo(center) > revealRadius) {
				continue;
			}
			living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
		}
	}

	private static void spawnAegisBurst(ServerLevel level, ServerPlayer player) {
		Vec3 pos = player.position();
		level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 1.0D, pos.z, ParticleCounts.scaled(24), 0.8D, 0.5D, 0.8D, 0.04D);
		level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.5D, pos.z, ParticleCounts.scaled(16), 0.5D, 0.5D, 0.5D, 0.02D);
	}
}