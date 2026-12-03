package com.voidarsenal.entity.stalker;

import com.geckolib.animation.RawAnimation;

public final class StalkerAnimations {
	public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.hollow_stalker.idle");
	public static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.hollow_stalker.walk");
	public static final RawAnimation CREEP = RawAnimation.begin().thenLoop("animation.hollow_stalker.creep");
	public static final RawAnimation LUNGE = RawAnimation.begin().thenPlay("animation.hollow_stalker.lunge");
	public static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.hollow_stalker.hurt");
	public static final RawAnimation DEATH = RawAnimation.begin().thenPlay("animation.hollow_stalker.death");

	private StalkerAnimations() {
	}
}