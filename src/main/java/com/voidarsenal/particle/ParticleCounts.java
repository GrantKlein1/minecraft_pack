package com.voidarsenal.particle;

import net.minecraft.util.RandomSource;

/**
 * Dawnforged / Void particle spawn counts scaled to 20% of authored counts.
 */
public final class ParticleCounts {
	private static final double MULTIPLIER = 0.2D;

	private ParticleCounts() {
	}

	public static int scaled(int count) {
		return (int) Math.round(count * MULTIPLIER);
	}

	public static int scaledLoopIterations(int iterations) {
		return (int) Math.round(iterations * MULTIPLIER);
	}

	/** When scaled count is below 1, spawn with probability {@code count * 0.2} instead of forcing one. */
	public static boolean roll(int count, RandomSource random) {
		double scaled = count * MULTIPLIER;
		if (scaled >= 1.0D) {
			return true;
		}
		return random.nextDouble() < scaled;
	}
}