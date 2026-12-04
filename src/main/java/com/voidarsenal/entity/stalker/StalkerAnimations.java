package com.voidarsenal.entity.stalker;

import com.geckolib.animation.RawAnimation;

public final class StalkerAnimations {
	public static final String COMBAT_CONTROLLER = "Combat";

	public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.hollow_stalker.idle");
	public static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.hollow_stalker.walk");
	public static final RawAnimation CREEP = RawAnimation.begin().thenLoop("animation.hollow_stalker.creep");
	public static final RawAnimation LUNGE = RawAnimation.begin().thenPlay("animation.hollow_stalker.lunge");
	public static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.hollow_stalker.hurt");
	public static final RawAnimation DEATH = RawAnimation.begin().thenPlay("animation.hollow_stalker.death");
	public static final RawAnimation GROUND_SLAM = RawAnimation.begin().thenPlay("animation.hollow_stalker.ground_slam");
	public static final RawAnimation TENDRIL_WHIP = RawAnimation.begin().thenPlay("animation.hollow_stalker.tendril_whip");
	public static final RawAnimation BLINK_AMBUSH = RawAnimation.begin().thenPlay("animation.hollow_stalker.blink_ambush");

	public static final String TRIGGER_GROUND_SLAM = "ground_slam";
	public static final String TRIGGER_TENDRIL_WHIP = "tendril_whip";
	public static final String TRIGGER_BLINK_AMBUSH = "blink_ambush";

	private StalkerAnimations() {
	}
}