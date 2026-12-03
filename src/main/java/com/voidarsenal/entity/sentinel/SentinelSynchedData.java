package com.voidarsenal.entity.sentinel;

import com.voidarsenal.mixin.MobMobFlagsAccessor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/**
 * Beam-cast animation sync packed into spare bits of vanilla {@link Mob#DATA_MOB_FLAGS_ID}
 * (26.3 allows at most 16 entity data slots; PathfinderMob subclasses have none free).
 */
public final class SentinelSynchedData {
	private static final int FLAG_BEAM_CASTING = 8;

	private SentinelSynchedData() {
	}

	public static void define(SynchedEntityData.Builder builder) {
		// All sentinel sync uses repurposed mob-flag bits; nothing to register here.
	}

	public static boolean isBeamCasting(Entity entity) {
		return hasFlag(entity, FLAG_BEAM_CASTING);
	}

	public static void setBeamCasting(Entity entity, boolean value) {
		setFlag(entity, FLAG_BEAM_CASTING, value);
	}

	private static EntityDataAccessor<Byte> mobFlagsAccessor() {
		return MobMobFlagsAccessor.stalkerMobFlags();
	}

	private static boolean hasFlag(Entity entity, int flag) {
		return (getMobFlags(entity) & flag) != 0;
	}

	private static void setFlag(Entity entity, int flag, boolean value) {
		byte flags = getMobFlags(entity);
		if (value) {
			flags = (byte) (flags | flag);
		} else {
			flags = (byte) (flags & ~flag);
		}
		setMobFlags(entity, flags);
	}

	private static byte getMobFlags(Entity entity) {
		return mob(entity).getEntityData().get(mobFlagsAccessor());
	}

	private static void setMobFlags(Entity entity, byte flags) {
		mob(entity).getEntityData().set(mobFlagsAccessor(), flags);
	}

	private static Mob mob(Entity entity) {
		if (!(entity instanceof Mob mob)) {
			throw new IllegalStateException("Expected mob entity for sentinel sync state");
		}
		return mob;
	}
}