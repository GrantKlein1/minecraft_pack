package com.voidarsenal.entity.sentinel;

import com.voidarsenal.entity.HaloSentinelEntity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

public final class SentinelSynchedData {
	private static final EntityDataAccessor<Boolean> BEAM_CASTING = SynchedEntityData.defineId(
		HaloSentinelEntity.class,
		EntityDataSerializers.BOOLEAN
	);

	private SentinelSynchedData() {
	}

	public static void define(SynchedEntityData.Builder builder) {
		builder.define(BEAM_CASTING, false);
	}

	public static boolean isBeamCasting(HaloSentinelEntity sentinel) {
		return sentinel.getEntityData().get(BEAM_CASTING);
	}

	public static void setBeamCasting(HaloSentinelEntity sentinel, boolean value) {
		sentinel.getEntityData().set(BEAM_CASTING, value);
	}
}