package com.voidarsenal.particle;

/**
 * Dawnforged / Void particle spawn counts scaled to 60% (40% reduction), minimum 1.
 */
public final class ParticleCounts {
	private ParticleCounts() {
	}

	public static int scaled(int count) {
		return Math.max(1, (int) Math.round(count * 0.6D));
	}

	public static int scaledLoopIterations(int iterations) {
		return Math.max(1, (int) Math.round(iterations * 0.6D));
	}
}