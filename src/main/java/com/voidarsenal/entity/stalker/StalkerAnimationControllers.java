package com.voidarsenal.entity.stalker;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;

import com.voidarsenal.entity.HollowStalkerEntity;

public final class StalkerAnimationControllers {
	private StalkerAnimationControllers() {
	}

	public static void register(HollowStalkerEntity stalker, AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(stalker, "Death", 0, state -> {
			if (stalker.isDying()) {
				return state.setAndContinue(StalkerAnimations.DEATH);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>(stalker, "Hurt", 1, state -> {
			if (stalker.getHurtAnimTicksRemaining() > 0) {
				return state.setAndContinue(StalkerAnimations.HURT);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>(stalker, "Lunge", 2, state -> {
			if (stalker.getEntityData().get(StalkerSynchedData.LUNGING)) {
				return state.setAndContinue(StalkerAnimations.LUNGE);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>(stalker, "Move", 3, state -> {
			if (!stalker.isDying() && state.isMoving()) {
				if (stalker.getEntityData().get(StalkerSynchedData.CREEPING)) {
					return state.setAndContinue(StalkerAnimations.CREEP);
				}
				return state.setAndContinue(StalkerAnimations.WALK);
			}
			if (!stalker.isDying()) {
				return state.setAndContinue(StalkerAnimations.IDLE);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>(stalker, "Attack", 4, state -> {
			if (state.getDataOrDefault(com.geckolib.constant.DataTickets.SWINGING_ARM, false)) {
				return state.setAndContinue(StalkerAnimations.LUNGE);
			}
			return PlayState.STOP;
		}));
	}
}