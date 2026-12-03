package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;

public final class StalkerSynchedData {
	private static final byte FLAG_FROZEN_BY_LOOK = 1;
	private static final byte FLAG_CREEPING = 2;
	private static final byte FLAG_LUNGING = 4;
	private static final byte FLAG_DYING = 8;

	public static final EntityDataAccessor<Byte> STALKER_FLAGS = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.BYTE
	);
	public static final EntityDataAccessor<Byte> HURT_ANIM_TICKS = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.BYTE
	);
	public static final EntityDataAccessor<Integer> LUNGE_TARGET_ID = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.INT
	);
	public static final EntityDataAccessor<Integer> LUNGE_VFX_SEQ = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.INT
	);

	private StalkerSynchedData() {
	}

	public static void define(SynchedEntityData.Builder builder) {
		builder.define(STALKER_FLAGS, (byte) 0);
		builder.define(HURT_ANIM_TICKS, (byte) 0);
		builder.define(LUNGE_TARGET_ID, 0);
		builder.define(LUNGE_VFX_SEQ, 0);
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

	public static int getHurtAnimTicks(Entity entity) {
		return entity.getEntityData().get(HURT_ANIM_TICKS) & 0xFF;
	}

	public static void setHurtAnimTicks(Entity entity, int ticks) {
		entity.getEntityData().set(HURT_ANIM_TICKS, (byte) Math.clamp(ticks, 0, 255));
	}

	private static boolean hasFlag(Entity entity, byte flag) {
		return (entity.getEntityData().get(STALKER_FLAGS) & flag) != 0;
	}

	private static void setFlag(Entity entity, byte flag, boolean value) {
		byte flags = entity.getEntityData().get(STALKER_FLAGS);
		if (value) {
			flags = (byte) (flags | flag);
		} else {
			flags = (byte) (flags & ~flag);
		}
		entity.getEntityData().set(STALKER_FLAGS, flags);
	}
}