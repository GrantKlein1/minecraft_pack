package com.voidarsenal.entity.stalker;

import com.voidarsenal.mixin.MobMobFlagsAccessor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/**
 * Hollow stalker state packed into spare bits of vanilla {@link Mob#DATA_MOB_FLAGS_ID},
 * because 26.3 allows at most 16 entity data slots and monster subclasses have no free slots left.
 */
public final class StalkerSynchedData {
	private static final int FLAG_FROZEN_BY_LOOK = 8;
	private static final int FLAG_CREEPING = 16;
	private static final int FLAG_LUNGING = 32;
	private static final int FLAG_DYING = 64;

	private StalkerSynchedData() {
	}

	public static void define(SynchedEntityData.Builder builder) {
		// All stalker sync uses repurposed mob-flag bits; nothing to register here.
	}

	public static boolean isFrozenByLook(Entity entity) {
		return hasFlag(entity, FLAG_FROZEN_BY_LOOK);
	}

	public static void setFrozenByLook(Entity entity, boolean value) {
		setFlag(entity, FLAG_FROZEN_BY_LOOK, value);
	}

	public static boolean isCreeping(Entity entity) {
		return hasFlag(entity, FLAG_CREEPING);
	}

	public static void setCreeping(Entity entity, boolean value) {
		setFlag(entity, FLAG_CREEPING, value);
	}

	public static boolean isLunging(Entity entity) {
		return hasFlag(entity, FLAG_LUNGING);
	}

	public static void setLunging(Entity entity, boolean value) {
		setFlag(entity, FLAG_LUNGING, value);
	}

	public static boolean isDying(Entity entity) {
		return hasFlag(entity, FLAG_DYING);
	}

	public static void setDying(Entity entity, boolean value) {
		setFlag(entity, FLAG_DYING, value);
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
			throw new IllegalStateException("Expected mob entity for stalker sync state");
		}
		return mob;
	}
}