package com.voidarsenal.entity.stalker;

import com.voidarsenal.entity.HollowStalkerEntity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

public final class StalkerSynchedData {
	public static final EntityDataAccessor<Boolean> FROZEN_BY_LOOK = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	public static final EntityDataAccessor<Boolean> CREEPING = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	public static final EntityDataAccessor<Boolean> LUNGING = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	public static final EntityDataAccessor<Boolean> DYING = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.BOOLEAN
	);
	public static final EntityDataAccessor<Integer> HURT_ANIM_TICKS = SynchedEntityData.defineId(
		HollowStalkerEntity.class,
		EntityDataSerializers.INT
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
		builder.define(FROZEN_BY_LOOK, false);
		builder.define(CREEPING, false);
		builder.define(LUNGING, false);
		builder.define(DYING, false);
		builder.define(HURT_ANIM_TICKS, 0);
		builder.define(LUNGE_TARGET_ID, 0);
		builder.define(LUNGE_VFX_SEQ, 0);
	}
}