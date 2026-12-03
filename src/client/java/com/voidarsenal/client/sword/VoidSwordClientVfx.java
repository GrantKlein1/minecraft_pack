package com.voidarsenal.client.sword;

import com.voidarsenal.VoidArsenalMod;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.network.DashVfxS2CPayload;
import com.voidarsenal.network.SwordProcS2CPayload;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.sound.ModSounds;
import com.voidarsenal.sword.VoidRiftRegistration;
import com.voidarsenal.sword.VoidSwordAbilities;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class VoidSwordClientVfx {
	public static final String HELD_EFFECT_GAMETEST_MARKER = "voidarsenal: client gametest void sword held effect step";

	private static final int HELD_INTERVAL_TICKS = 4;
	private static final int RIFT_INTERVAL_TICKS = 3;
	private static final int CHARGE_INTERVAL_TICKS = 2;
	private static int clientTick;
	private static int chargeSoundCooldown;
	private static SoundEvent chargeHum;

	private VoidSwordClientVfx() {
	}

	public static void registerClientEffects() {
		ClientTickEvents.END_CLIENT_TICK.register(VoidSwordClientVfx::onClientTick);
	}

	public static void ensureChargeSound() {
		if (chargeHum != null) {
			return;
		}
		Identifier id = Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "item.void_sword.charge");
		SoundEvent registered = BuiltInRegistries.SOUND_EVENT.getValue(id);
		if (registered == null) {
			registered = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
		}
		chargeHum = registered;
	}

	private static void onClientTick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		clientTick++;
		if (minecraft.player != null) {
			tickLocalHeldAndCharge(minecraft, minecraft.player);
		}
		if (clientTick % HELD_INTERVAL_TICKS == 0) {
			for (Entity entity : level.entitiesForRendering()) {
				if (entity instanceof Player player && player != minecraft.player && holdsVoidSword(player)) {
					spawnHeldWisps(level, player, false);
				}
			}
		}
		if (clientTick % RIFT_INTERVAL_TICKS == 0) {
			tickRiftAmbience(level, minecraft.player);
		}
	}

	private static void tickLocalHeldAndCharge(Minecraft minecraft, LocalPlayer player) {
		if (holdsVoidSword(player)) {
			ClientLevel level = minecraft.level;
			if (level == null) {
				return;
			}
			if (clientTick % HELD_INTERVAL_TICKS == 0) {
				spawnHeldWisps(level, player, true);
			}
			if (player.isUsingItem() && isUsingVoidSword(player) && clientTick % CHARGE_INTERVAL_TICKS == 0) {
				spawnChargeConverge(level, player);
				playChargeHum(minecraft, player);
			}
		}
	}

	public static void runHeldEffectSelfTest(LocalPlayer player) {
		if (player == null) {
			return;
		}
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		spawnHeldWisps(level, player, true);
		spawnHeldWisps(level, player, true);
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
			spawnMotes(level, at, ParticleCounts.scaled(14), 0.35D);
			level.playLocalSound(at.x, at.y, at.z, ModSounds.VOID_SWORD_PROC, SoundSource.PLAYERS, 0.9F, 1.05F, false);
		}
		if (attacker != null) {
			Vec3 at = attacker.position().add(0.0D, attacker.getBbHeight() * 0.5D, 0.0D);
			spawnMotes(level, at, ParticleCounts.scaled(6), 0.2D);
		}
	}

	public static void dashTrail(DashVfxS2CPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		Entity entity = level.getEntity(payload.entityId());
		Vec3 start;
		Vec3 motion;
		if (entity != null) {
			start = entity.position().add(0.0D, 0.55D, 0.0D);
			motion = entity.getDeltaMovement();
			level.playLocalSound(
				entity.getX(),
				entity.getY(),
				entity.getZ(),
				ModSounds.VOID_DASH,
				SoundSource.PLAYERS,
				0.85F,
				1.0F,
				false
			);
		} else {
			start = new Vec3(payload.x(), payload.y() + 0.55D, payload.z());
			motion = Vec3.ZERO;
		}
		spawnDashMoteTrail(level, start, motion);
	}

	private static void spawnDashMoteTrail(ClientLevel level, Vec3 start, Vec3 motion) {
		var random = level.getRandom();
		Vec3 back = motion.lengthSqr() > 1.0E-5D ? motion.normalize().scale(-0.35D) : new Vec3(0.0D, 0.0D, -0.35D);
		for (int i = 0; i < ParticleCounts.scaledLoopIterations(18); i++) {
			double t = i / 17.0D;
			Vec3 at = start.add(back.scale(t * 2.2D));
			double ox = (random.nextDouble() - 0.5D) * 0.22D;
			double oy = (random.nextDouble() - 0.5D) * 0.18D;
			double oz = (random.nextDouble() - 0.5D) * 0.22D;
			level.addParticle(
				ModParticles.VOID_MOTE,
				at.x + ox,
				at.y + oy,
				at.z + oz,
				-motion.x * 0.02D,
				0.015D,
				-motion.z * 0.02D
			);
		}
	}

	private static void tickRiftAmbience(ClientLevel level, Player viewPlayer) {
		if (viewPlayer == null) {
			return;
		}
		Vec3 eyes = viewPlayer.getEyePosition();
		for (Entity entity : level.entitiesForRendering()) {
			if (entity.getType() != VoidRiftRegistration.VOID_RIFT) {
				continue;
			}
			if (entity.position().distanceToSqr(eyes) > 48.0D * 48.0D) {
				continue;
			}
			spawnRiftSpiral(level, entity, entity.tickCount);
		}
	}

	private static void spawnRiftSpiral(ClientLevel level, Entity rift, int tick) {
		var random = level.getRandom();
		Vec3 center = rift.position().add(0.0D, 0.45D, 0.0D);
		double angle = tick * 0.35D;
		double radius = 1.0D + 0.12D * Mth.sin(tick * 0.17F);
		double x = center.x + Math.cos(angle) * radius;
		double z = center.z + Math.sin(angle) * radius;
		double y = center.y + (random.nextDouble() - 0.5D) * 0.35D;
		double toX = (center.x - x) * 0.09D;
		double toY = (center.y - y) * 0.06D;
		double toZ = (center.z - z) * 0.09D;
		if (ParticleCounts.roll(1, level.getRandom())) {
			level.addParticle(ModParticles.VOID_MOTE, x, y, z, toX, toY, toZ);
		}
	}

	private static void spawnHeldWisps(ClientLevel level, LivingEntity holder, boolean localPlayer) {
		Vec3 at = swordEffectOrigin(holder);
		var random = level.getRandom();
		int wisps = ParticleCounts.scaled(1);
		for (int i = 0; i < wisps; i++) {
			double ox = (random.nextDouble() - 0.5D) * 0.25D;
			double oy = random.nextDouble() * 0.35D;
			double oz = (random.nextDouble() - 0.5D) * 0.25D;
			level.addParticle(
				ModParticles.VOID_MOTE,
				at.x + ox,
				at.y + oy,
				at.z + oz,
				0.0D,
				0.012D + random.nextDouble() * 0.01D,
				0.0D
			);
		}
		if (clientTick % (HELD_INTERVAL_TICKS * 2) == 0 && ParticleCounts.roll(1, level.getRandom())) {
			level.addParticle(
				ModParticles.VOID_MOTE,
				at.x,
				at.y + 0.1D,
				at.z,
				0.0D,
				0.03D,
				0.0D
			);
		}
	}

	private static void spawnChargeConverge(ClientLevel level, LocalPlayer player) {
		ItemStack stack = player.getUseItem();
		int total = player.getUseItemRemainingTicks();
		int useDuration = stack.getUseDuration(player);
		int used = Mth.clamp(useDuration - total, 0, useDuration);
		float charge = Mth.clamp(used / (float) VoidSwordAbilities.MIN_RIFT_CHARGE_TICKS, 0.0F, 1.2F);

		Vec3 blade = swordEffectOrigin(player).add(player.getLookAngle().scale(0.35D));
		var random = level.getRandom();
		for (int i = 0; i < ParticleCounts.scaledLoopIterations(2); i++) {
			double radius = 0.65D + (1.0D - charge) * 0.55D;
			double angle = random.nextDouble() * Math.PI * 2.0D;
			Vec3 offset = new Vec3(Math.cos(angle) * radius, (random.nextDouble() - 0.2D) * 0.5D, Math.sin(angle) * radius);
			Vec3 spawn = blade.add(offset);
			Vec3 delta = blade.subtract(spawn).scale(0.08D + charge * 0.05D);
			level.addParticle(ModParticles.VOID_MOTE, spawn.x, spawn.y, spawn.z, delta.x, delta.y, delta.z);
		}
	}

	private static void playChargeHum(Minecraft minecraft, LocalPlayer player) {
		if (chargeSoundCooldown > 0) {
			chargeSoundCooldown--;
			return;
		}
		ensureChargeSound();
		ItemStack stack = player.getUseItem();
		int total = player.getUseItemRemainingTicks();
		int useDuration = stack.getUseDuration(player);
		int used = Mth.clamp(useDuration - total, 0, useDuration);
		float charge = Mth.clamp(used / (float) VoidSwordAbilities.MIN_RIFT_CHARGE_TICKS, 0.0F, 1.2F);
		float pitch = 0.75F + charge * 0.45F;
		float volume = 0.35F + charge * 0.25F;
		ClientLevel level = minecraft.level;
		if (level == null || chargeHum == null) {
			return;
		}
		level.playLocalSound(
			player.getX(),
			player.getY(),
			player.getZ(),
			chargeHum,
			SoundSource.PLAYERS,
			volume,
			pitch,
			false
		);
		chargeSoundCooldown = 6;
	}

	private static Vec3 swordEffectOrigin(LivingEntity entity) {
		Vec3 look = entity.getLookAngle();
		return entity.position()
			.add(0.0D, entity.getBbHeight() * 0.62D, 0.0D)
			.add(look.x * 0.45D, look.y * 0.45D - 0.15D, look.z * 0.45D);
	}

	private static boolean holdsVoidSword(LivingEntity entity) {
		return entity.getMainHandItem().is(ModItems.VOID_SWORD) || entity.getOffhandItem().is(ModItems.VOID_SWORD);
	}

	private static boolean isUsingVoidSword(Player player) {
		return player.getUseItem().is(ModItems.VOID_SWORD);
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