package com.voidarsenal.client.armor;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.voidarsenal.armor.DawnArmorSets;
import com.voidarsenal.armor.VoidArmorSets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public final class VoidArmorEmissivePulse {
	public static final ThreadLocal<Integer> CURRENT_ENTITY_ID = new ThreadLocal<>();

	private static final int BOOST_TICKS = 24;
	private static final Map<Integer, Boost> BOOSTS = new ConcurrentHashMap<>();

	private VoidArmorEmissivePulse() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null) {
				return;
			}
			tickBoosts();
		});
	}

	public static void triggerBoost(int entityId, String material) {
		BOOSTS.put(entityId, new Boost(material, BOOST_TICKS));
	}

	public static float intensityForEntity(int entityId, String material) {
		float ambient = ambientPulse(clientGameTime(), material);
		Boost boost = BOOSTS.get(entityId);
		if (boost != null && material.equals(boost.material)) {
			float boostFactor = boost.remaining / (float) BOOST_TICKS;
			return Math.min(1.0F, ambient + 0.55F * boostFactor);
		}
		return ambient;
	}

	public static String materialForLiving(LivingEntity entity) {
		VoidArmorSets voidSet = VoidArmorSets.fullSetWorn(entity);
		if (voidSet != null) {
			return voidSet.materialId();
		}
		DawnArmorSets dawnSet = DawnArmorSets.fullSetWorn(entity);
		return dawnSet == null ? null : dawnSet.materialId();
	}

	private static float ambientPulse(float time, String material) {
		if (material == null) {
			return 0.0F;
		}
		double wave = (Math.sin(time * 0.12F) + 1.0) * 0.5;
		return (float) (0.25 + 0.35 * wave);
	}

	private static float clientGameTime() {
		Minecraft client = Minecraft.getInstance();
		return client.level == null ? 0.0F : client.level.getGameTime() + client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	private static void tickBoosts() {
		Iterator<Map.Entry<Integer, Boost>> iterator = BOOSTS.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<Integer, Boost> entry = iterator.next();
			Boost boost = entry.getValue();
			boost.remaining--;
			if (boost.remaining <= 0) {
				iterator.remove();
			}
		}
	}

	private static final class Boost {
		private final String material;
		private int remaining;

		private Boost(String material, int remaining) {
			this.material = material;
			this.remaining = remaining;
		}
	}
}