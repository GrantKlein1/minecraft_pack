package com.voidarsenal.client.dawnblade;

import com.voidarsenal.dawnblade.DawnbladeAbilities;
import com.voidarsenal.particle.ParticleCounts;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.network.AegisVfxS2CPayload;
import com.voidarsenal.network.RadianceProcS2CPayload;
import com.voidarsenal.network.SunburstVfxS2CPayload;
import com.voidarsenal.sound.ModSounds;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class DawnbladeClientVfx {
	public static final String HELD_EFFECT_GAMETEST_MARKER = "voidarsenal: client gametest dawnblade held effect step";

	private static final int HELD_INTERVAL_TICKS = 4;
	private static final int CHARGE_INTERVAL_TICKS = 5;
	private static final int AEGIS_SHELL_INTERVAL_TICKS = 5;
	private static final int AEGIS_SHELL_POINTS = 24;
	private static final double GOLDEN_RATIO = 1.618033988749895D;
	private static int clientTick;

	private static final java.util.Map<Integer, Integer> AEGIS_END_BY_ENTITY = new java.util.HashMap<>();
	private static int aegisStartTick;
	private static Vec3 aegisDomeCenter;

	private DawnbladeClientVfx() {
	}

	public static void registerClientEffects() {
		ClientTickEvents.END_CLIENT_TICK.register(DawnbladeClientVfx::onClientTick);
	}

	public static boolean isAegisActiveForEntity(int entityId) {
		Integer until = AEGIS_END_BY_ENTITY.get(entityId);
		return until != null && clientTick < until;
	}

	public static boolean isAegisDomeActive() {
		return AEGIS_END_BY_ENTITY.values().stream().anyMatch(end -> clientTick < end);
	}

	public static Vec3 aegisDomeCenter() {
		return aegisDomeCenter;
	}

	public static float aegisDomeAgeTicks() {
		return clientTick - aegisStartTick;
	}

	private static void onClientTick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		clientTick++;
		updateAegisDomeFollow(level);
		if (minecraft.player != null) {
			tickLocalHeldAndCharge(minecraft, minecraft.player);
		}
		if (clientTick % HELD_INTERVAL_TICKS == 0) {
			for (Entity entity : level.entitiesForRendering()) {
				if (entity instanceof Player player && player != minecraft.player && holdsDawnblade(player)) {
					spawnHeldSparks(level, player, false);
				}
			}
		}
		if (isAegisDomeActive() && clientTick % AEGIS_SHELL_INTERVAL_TICKS == 0) {
			spawnAegisFibonacciShell(level);
		}
	}

	private static void updateAegisDomeFollow(ClientLevel level) {
		AEGIS_END_BY_ENTITY.entrySet().removeIf(entry -> clientTick >= entry.getValue());
		if (!isAegisDomeActive()) {
			aegisDomeCenter = null;
			return;
		}
		aegisDomeCenter = null;
		for (int entityId : AEGIS_END_BY_ENTITY.keySet()) {
			Entity entity = level.getEntity(entityId);
			if (entity != null) {
				aegisDomeCenter = entity.position();
				break;
			}
		}
	}

	private static void tickLocalHeldAndCharge(Minecraft minecraft, LocalPlayer player) {
		if (!holdsDawnblade(player)) {
			return;
		}
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		if (clientTick % HELD_INTERVAL_TICKS == 0) {
			spawnHeldSparks(level, player, true);
		}
		if (player.isUsingItem() && isUsingDawnblade(player) && clientTick % CHARGE_INTERVAL_TICKS == 0) {
			spawnChargeSparks(level, player);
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
		spawnHeldSparks(level, player, true);
		spawnHeldSparks(level, player, true);
	}

	public static void sunburst(SunburstVfxS2CPayload payload) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		Vec3 at = new Vec3(payload.x(), payload.y(), payload.z());
		int steps = 8;
		for (int y = 0; y < steps; y++) {
			double yy = at.y + y;
			if (ParticleCounts.roll(1, level.getRandom())) {
				level.addParticle(ParticleTypes.END_ROD, at.x, yy, at.z, 0.0D, 0.02D, 0.0D);
			}
		}
		level.playLocalSound(at.x, at.y, at.z, ModSounds.DAWNBLADE_SUNBURST, SoundSource.PLAYERS, 0.85F, 1.0F, false);
	}

	public static void aegis(AegisVfxS2CPayload payload) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		AEGIS_END_BY_ENTITY.put(payload.playerId(), clientTick + DawnbladeAbilities.AEGIS_DURATION_TICKS);
		aegisDomeCenter = new Vec3(payload.x(), payload.y(), payload.z());
		aegisStartTick = clientTick;

		Vec3 at = new Vec3(payload.x(), payload.y() + 1.0D, payload.z());
		if (ParticleCounts.roll(1, level.getRandom())) {
			level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, 0.0D, 0.06D, 0.0D);
		}
		level.playLocalSound(at.x, at.y, at.z, ModSounds.DAWNBLADE_AEGIS, SoundSource.PLAYERS, 0.9F, 1.05F, false);
		spawnAegisFibonacciShell(level);
	}

	public static void radianceProc(RadianceProcS2CPayload payload) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		Vec3 at = new Vec3(payload.x(), payload.y() + 0.5D, payload.z());
		for (int i = 0; i < ParticleCounts.scaledLoopIterations(8); i++) {
			level.addParticle(
				ParticleTypes.END_ROD,
				at.x,
				at.y,
				at.z,
				(Mth.sin(i) * 0.08D),
				0.04D,
				(Mth.cos(i) * 0.08D)
			);
		}
	}

	private static void spawnHeldSparks(ClientLevel level, LivingEntity entity, boolean firstPerson) {
		Vec3 hand = entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
		var random = entity.getRandom();
		if (ParticleCounts.roll(1, random)) {
			level.addParticle(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 0.0D, 0.03D, 0.0D);
		}
		if (firstPerson || clientTick % 8 == 0) {
			if (ParticleCounts.roll(1, random)) {
				level.addParticle(ParticleTypes.END_ROD, hand.x, hand.y + 0.2D, hand.z, 0.0D, 0.05D, 0.0D);
			}
		}
	}

	private static void spawnChargeSparks(ClientLevel level, LivingEntity entity) {
		ItemStack stack = entity.getUseItem();
		int remaining = entity.getUseItemRemainingTicks();
		int useDuration = stack.getUseDuration(entity);
		int ticksUsing = useDuration - remaining;
		float charge = Mth.clamp(ticksUsing / (float) DawnbladeAbilities.SUNBURST_MIN_CHARGE_TICKS, 0.0F, 1.2F);
		var random = entity.getRandom();
		double radius = 1.2D + random.nextDouble() * 0.6D;
		double yOffset = 0.1D + random.nextDouble() * 0.5D;
		int count = Mth.clamp(2 + (int) (charge * 1.0F), 2, 3);
		float yaw = entity.getYRot() * Mth.DEG_TO_RAD;
		Vec3 feet = entity.position().add(0.0D, yOffset, 0.0D);
		for (int i = 0; i < count; i++) {
			double angle = (Mth.TWO_PI * i / count) + yaw;
			double x = feet.x + Math.cos(angle) * radius;
			double z = feet.z + Math.sin(angle) * radius;
			level.addParticle(
				ParticleTypes.FLAME,
				x,
				feet.y,
				z,
				0.0D,
				0.04D,
				0.0D
			);
		}
	}

	private static void spawnAegisFibonacciShell(ClientLevel level) {
		if (aegisDomeCenter == null) {
			return;
		}
		double radius = DawnbladeAbilities.AEGIS_RADIUS_BLOCKS;
		Vec3 center = aegisDomeCenter.add(0.0D, 1.0D, 0.0D);
		for (int i = 0; i < AEGIS_SHELL_POINTS; i++) {
			double t = i / (double) AEGIS_SHELL_POINTS;
			double phi = Math.acos(1.0D - 2.0D * t);
			double theta = Mth.TWO_PI * (i / GOLDEN_RATIO);
			double x = center.x + radius * Math.sin(phi) * Math.cos(theta);
			double y = center.y + radius * Math.cos(phi);
			double z = center.z + radius * Math.sin(phi) * Math.sin(theta);
			level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.01D, 0.0D);
		}
	}

	private static boolean holdsDawnblade(LivingEntity entity) {
		return entity.getMainHandItem().is(ModItems.DAWNBLADE) || entity.getOffhandItem().is(ModItems.DAWNBLADE);
	}

	private static boolean isUsingDawnblade(Player player) {
		ItemStack stack = player.getUseItem();
		return !stack.isEmpty() && stack.is(ModItems.DAWNBLADE);
	}
}