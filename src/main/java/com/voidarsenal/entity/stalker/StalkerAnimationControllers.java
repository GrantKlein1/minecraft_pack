package com.voidarsenal.entity.stalker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;

import com.voidarsenal.entity.HollowStalkerEntity;

public final class StalkerAnimationControllers {
	private StalkerAnimationControllers() {
	}

	public static void register(HollowStalkerEntity stalker, AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(StalkerAnimations.COMBAT_CONTROLLER, state -> PlayState.STOP)
			.receiveTriggeredAnimations()
			.triggerableAnim(StalkerAnimations.TRIGGER_GROUND_SLAM, StalkerAnimations.GROUND_SLAM)
			.triggerableAnim(StalkerAnimations.TRIGGER_TENDRIL_WHIP, StalkerAnimations.TENDRIL_WHIP)
			.triggerableAnim(StalkerAnimations.TRIGGER_BLINK_AMBUSH, StalkerAnimations.BLINK_AMBUSH));

		controllers.add(new AnimationController<>("Death", state -> {
			if (stalker.isDying()) {
				return state.setAndContinue(StalkerAnimations.DEATH);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Hurt", state -> {
			if (stalker.getHurtAnimTicksRemaining() > 0) {
				return state.setAndContinue(StalkerAnimations.HURT);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Lunge", state -> {
			if (StalkerSynchedData.isLunging(stalker)) {
				return state.setAndContinue(StalkerAnimations.LUNGE);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Move", state -> {
			if (!stalker.isDying() && state.isMoving()) {
				if (StalkerSynchedData.isCreeping(stalker)) {
					return state.setAndContinue(StalkerAnimations.CREEP);
				}
				return state.setAndContinue(StalkerAnimations.WALK);
			}
			if (!stalker.isDying()) {
				return state.setAndContinue(StalkerAnimations.IDLE);
			}
			return PlayState.STOP;
		}));
	}
}