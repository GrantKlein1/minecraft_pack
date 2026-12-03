package com.voidarsenal.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Mob;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Mob.class)
public class MobMobFlagsAccessor {
	@Accessor("DATA_MOB_FLAGS_ID")
	private static EntityDataAccessor<Byte> voidarsenal$dataMobFlagsId;

	public static EntityDataAccessor<Byte> stalkerMobFlags() {
		return voidarsenal$dataMobFlagsId;
	}
}