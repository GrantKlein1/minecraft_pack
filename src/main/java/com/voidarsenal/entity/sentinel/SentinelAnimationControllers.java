package com.voidarsenal.entity.sentinel;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;

import com.voidarsenal.entity.HaloSentinelEntity;

public final class SentinelAnimationControllers {
	private SentinelAnimationControllers() {
	}

	public static void register(HaloSentinelEntity sentinel, AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>("Beam", state -> {
			if (sentinel.isBeamCasting()) {
				return state.setAndContinue(SentinelAnimations.BEAM_CAST);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Move", state -> {
			if (state.isMoving()) {
				return state.setAndContinue(SentinelAnimations.WALK);
			}
			return state.setAndContinue(SentinelAnimations.IDLE);
		}));
	}
}