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
	private static final int CHARGE_INTERVAL_TICKS = 2;
	private static int clientTick;

	private DawnbladeClientVfx() {
	}

	public static void registerClientEffects() {
		ClientTickEvents.END_CLIENT_TICK.register(DawnbladeClientVfx::onClientTick);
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
				if (entity instanceof Player player && player != minecraft.player && holdsDawnblade(player)) {
					spawnHeldSparks(level, player, false);
				}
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
		int steps = ParticleCounts.scaledLoopIterations(17);
		for (int y = 0; y < steps; y++) {
			double yy = y * 16.0D / Math.max(1, steps - 1);
			level.addParticle(ParticleTypes.END_ROD, at.x, at.y + yy, at.z, 0.0D, 0.02D, 0.0D);
		}
		level.playLocalSound(at.x, at.y, at.z, ModSounds.DAWNBLADE_SUNBURST, SoundSource.PLAYERS, 0.85F, 1.0F, false);
	}

	public static void aegis(AegisVfxS2CPayload payload) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		Vec3 at = new Vec3(payload.x(), payload.y() + 1.0D, payload.z());
		level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, 0.0D, 0.06D, 0.0D);
		level.playLocalSound(at.x, at.y, at.z, ModSounds.DAWNBLADE_AEGIS, SoundSource.PLAYERS, 0.9F, 1.05F, false);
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
		level.addParticle(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 0.0D, 0.03D, 0.0D);
		if (firstPerson || clientTick % 8 == 0) {
			level.addParticle(ParticleTypes.END_ROD, hand.x, hand.y + 0.2D, hand.z, 0.0D, 0.05D, 0.0D);
		}
	}

	private static void spawnChargeSparks(ClientLevel level, LivingEntity entity) {
		ItemStack stack = entity.getUseItem();
		int remaining = entity.getUseItemRemainingTicks();
		int useDuration = stack.getUseDuration(entity);
		int ticksUsing = useDuration - remaining;
		float charge = Mth.clamp(ticksUsing / (float) DawnbladeAbilities.SUNBURST_MIN_CHARGE_TICKS, 0.0F, 1.2F);
		Vec3 eye = entity.getEyePosition();
		Vec3 look = entity.getLookAngle().scale(0.8D);
		Vec3 at = eye.add(look);
		int count = ParticleCounts.scaled((int) (4 + charge * 8));
		var random = entity.getRandom();
		for (int i = 0; i < count; i++) {
			level.addParticle(
				ParticleTypes.FLAME,
				at.x + (random.nextDouble() - 0.5D) * 0.4D,
				at.y + (random.nextDouble() - 0.5D) * 0.4D,
				at.z + (random.nextDouble() - 0.5D) * 0.4D,
				-look.x * 0.02D,
				-look.y * 0.02D,
				-look.z * 0.02D
			);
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