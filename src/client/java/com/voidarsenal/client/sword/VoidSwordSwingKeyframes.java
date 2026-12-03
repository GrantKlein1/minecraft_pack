package com.voidarsenal.client.sword;

/**
 * Extra first-person rotation offsets (degrees) layered on the stab attack animation.
 * Progress is normalized swing progress {@code [0, 1]}.
 */
import com.voidarsenal.sword.VoidSwordSwingConstants;

public final class VoidSwordSwingKeyframes {
	public static final int DURATION_TICKS = VoidSwordSwingConstants.ATTACK_ANIMATION_TICKS;

	public record Keyframe(float progress, float pitchX, float yawY, float rollZ) {
	}

	public static final Keyframe[] KEYFRAMES = {
		new Keyframe(0.00F, 0.0F, 0.0F, 0.0F),
		new Keyframe(0.12F, -6.0F, 14.0F, -8.0F),
		new Keyframe(0.30F, -18.0F, 32.0F, -22.0F),
		new Keyframe(0.50F, -28.0F, 24.0F, -30.0F),
		new Keyframe(0.68F, -14.0F, -6.0F, 12.0F),
		new Keyframe(0.85F, -4.0F, -10.0F, 6.0F),
		new Keyframe(1.00F, 0.0F, 0.0F, 0.0F),
	};

	private VoidSwordSwingKeyframes() {
	}

	public static float[] sample(float swingProgress) {
		if (swingProgress <= KEYFRAMES[0].progress()) {
			Keyframe k = KEYFRAMES[0];
			return new float[] {k.pitchX(), k.yawY(), k.rollZ()};
		}
		if (swingProgress >= KEYFRAMES[KEYFRAMES.length - 1].progress()) {
			Keyframe k = KEYFRAMES[KEYFRAMES.length - 1];
			return new float[] {k.pitchX(), k.yawY(), k.rollZ()};
		}
		for (int i = 0; i < KEYFRAMES.length - 1; i++) {
			Keyframe a = KEYFRAMES[i];
			Keyframe b = KEYFRAMES[i + 1];
			if (swingProgress >= a.progress() && swingProgress <= b.progress()) {
				float span = b.progress() - a.progress();
				float t = span <= 0.0F ? 0.0F : (swingProgress - a.progress()) / span;
				return new float[] {
					lerp(a.pitchX(), b.pitchX(), t),
					lerp(a.yawY(), b.yawY(), t),
					lerp(a.rollZ(), b.rollZ(), t),
				};
			}
		}
		return new float[] {0.0F, 0.0F, 0.0F};
	}

	private static float lerp(float from, float to, float t) {
		return from + (to - from) * t;
	}
}