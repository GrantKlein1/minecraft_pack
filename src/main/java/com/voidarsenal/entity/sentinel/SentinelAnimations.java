package com.voidarsenal.entity.sentinel;

import com.geckolib.animation.RawAnimation;

public final class SentinelAnimations {
	public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.halo_sentinel.idle");
	public static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.halo_sentinel.walk");
	public static final RawAnimation BEAM_CAST = RawAnimation.begin().thenPlay("animation.halo_sentinel.beam_cast");

	private SentinelAnimations() {
	}
}