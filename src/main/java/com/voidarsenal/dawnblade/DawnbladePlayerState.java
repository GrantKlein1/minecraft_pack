package com.voidarsenal.dawnblade;

import com.voidarsenal.item.ModItems;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.WeakHashMap;

public final class DawnbladePlayerState {
	private static final ItemStack COOLDOWN_MARKER = new ItemStack(ModItems.DAWNBLADE);
	private static final WeakHashMap<ServerPlayer, Integer> AEGIS_UNTIL = new WeakHashMap<>();
	private static final WeakHashMap<ServerPlayer, Integer> HEAL_COOLDOWN_UNTIL = new WeakHashMap<>();
	private static final WeakHashMap<ServerPlayer, Integer> SUNBURST_COOLDOWN_UNTIL = new WeakHashMap<>();
	private static final WeakHashMap<ServerPlayer, Integer> AEGIS_ABILITY_COOLDOWN_UNTIL = new WeakHashMap<>();

	private DawnbladePlayerState() {
	}

	public static void activateAegis(ServerPlayer player, int durationTicks) {
		AEGIS_UNTIL.put(player, player.tickCount + durationTicks);
	}

	public static boolean isAegisActive(ServerPlayer player) {
		Integer until = AEGIS_UNTIL.get(player);
		return until != null && player.tickCount < until;
	}

	public static void startSunburstCooldown(ServerPlayer player, int ticks) {
		SUNBURST_COOLDOWN_UNTIL.put(player, player.tickCount + ticks);
		syncCooldownOverlay(player);
	}

	public static void startAegisAbilityCooldown(ServerPlayer player, int ticks) {
		AEGIS_ABILITY_COOLDOWN_UNTIL.put(player, player.tickCount + ticks);
		syncCooldownOverlay(player);
	}

	public static boolean isSunburstOnCooldown(ServerPlayer player) {
		Integer until = SUNBURST_COOLDOWN_UNTIL.get(player);
		return until != null && player.tickCount < until;
	}

	public static boolean isAegisAbilityOnCooldown(ServerPlayer player) {
		Integer until = AEGIS_ABILITY_COOLDOWN_UNTIL.get(player);
		return until != null && player.tickCount < until;
	}

	public static void syncCooldownOverlay(ServerPlayer player) {
		int now = player.tickCount;
		int sunburst = remaining(SUNBURST_COOLDOWN_UNTIL.get(player), now);
		int aegis = remaining(AEGIS_ABILITY_COOLDOWN_UNTIL.get(player), now);
		int max = Math.max(sunburst, aegis);
		if (max > 0) {
			player.getCooldowns().addCooldown(COOLDOWN_MARKER, max);
		}
	}

	private static int remaining(Integer until, int now) {
		if (until == null) {
			return 0;
		}
		return Math.max(0, until - now);
	}

	public static boolean tryRadiantHeal(ServerPlayer player, int cooldownTicks) {
		int now = player.tickCount;
		Integer until = HEAL_COOLDOWN_UNTIL.get(player);
		if (until != null && now < until) {
			return false;
		}
		HEAL_COOLDOWN_UNTIL.put(player, now + cooldownTicks);
		return true;
	}
}