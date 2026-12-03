package com.voidarsenal.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import com.voidarsenal.entity.stalker.StalkerAnimations;
import com.voidarsenal.entity.stalker.StalkerDeathHandler;
import com.voidarsenal.entity.stalker.StalkerGoalRegistrar;
import com.voidarsenal.entity.stalker.StalkerSynchedData;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public class HollowStalkerEntity extends Monster implements GeoEntity {
	private static final int HURT_ANIM_TICKS = 10;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private boolean dying;
	private int deathAnimTicks;
	private DamageSource pendingDeathSource;

	public HollowStalkerEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 30.0D)
			.add(Attributes.ATTACK_DAMAGE, 5.0D)
			.add(Attributes.ARMOR, 4.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.27D)
			.add(Attributes.FOLLOW_RANGE, 24.0D)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.1D);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		StalkerSynchedData.define(builder);
	}

	@Override
	protected void registerGoals() {
		StalkerGoalRegistrar.register(this);
	}

	public void addStalkerGoals(Goal... goals) {
		int priority = 0;
		for (Goal goal : goals) {
			this.goalSelector.addGoal(priority++, goal);
		}
	}

	public void addStalkerTargets(Goal... goals) {
		int priority = 1;
		for (Goal goal : goals) {
			this.targetSelector.addGoal(priority++, goal);
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>("Death", state -> {
			HollowStalkerEntity stalker = (HollowStalkerEntity) state.getAnimatable();
			if (stalker.isDying()) {
				return state.setAndContinue(StalkerAnimations.DEATH);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Hurt", state -> {
			HollowStalkerEntity stalker = (HollowStalkerEntity) state.getAnimatable();
			if (stalker.getHurtAnimTicksRemaining() > 0) {
				return state.setAndContinue(StalkerAnimations.HURT);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Lunge", state -> {
			HollowStalkerEntity stalker = (HollowStalkerEntity) state.getAnimatable();
			if (stalker.getEntityData().get(StalkerSynchedData.LUNGING)) {
				return state.setAndContinue(StalkerAnimations.LUNGE);
			}
			return PlayState.STOP;
		}));
		controllers.add(new AnimationController<>("Move", state -> {
			HollowStalkerEntity stalker = (HollowStalkerEntity) state.getAnimatable();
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
		controllers.add(new AnimationController<>("Attack", state -> {
			if (state.getDataOrDefault(com.geckolib.constant.DataTickets.SWINGING_ARM, false)) {
				return state.setAndContinue(StalkerAnimations.LUNGE);
			}
			return PlayState.STOP;
		}));
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getHurtAnimTicksRemaining() > 0) {
			int ticks = this.getHurtAnimTicksRemaining() - 1;
			this.getEntityData().set(StalkerSynchedData.HURT_ANIM_TICKS, ticks);
		}
		StalkerDeathHandler.tickDeath(this);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (this.isDying()) {
			return false;
		}
		if (StalkerDeathHandler.tryAbsorbFatalDamage(this, amount, source)) {
			return true;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive()) {
			this.getEntityData().set(StalkerSynchedData.HURT_ANIM_TICKS, HURT_ANIM_TICKS);
		}
		return hurt;
	}

	public void beginDying(DamageSource source) {
		this.dying = true;
		this.deathAnimTicks = 0;
		this.pendingDeathSource = source;
		this.getEntityData().set(StalkerSynchedData.DYING, true);
		this.setHealth(0.5F);
		this.invulnerableTime = 40;
		this.getNavigation().stop();
		this.playSound(this.getDeathSound(), this.getSoundVolume(), this.getVoicePitch());
	}

	public void finishDying(ServerLevel level) {
		if (this.pendingDeathSource != null) {
			this.dropAllDeathLoot(level, this.pendingDeathSource);
		}
		this.discard();
	}

	public boolean isDying() {
		return this.dying || this.getEntityData().get(StalkerSynchedData.DYING);
	}

	public int getDeathAnimTicks() {
		return this.deathAnimTicks;
	}

	public void setDeathAnimTicks(int deathAnimTicks) {
		this.deathAnimTicks = deathAnimTicks;
	}

	public int getHurtAnimTicksRemaining() {
		return this.getEntityData().get(StalkerSynchedData.HURT_ANIM_TICKS);
	}

	public boolean isFrozenByLook() {
		return this.getEntityData().get(StalkerSynchedData.FROZEN_BY_LOOK);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.HOLLOW_STALKER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource damageSource) {
		return ModSounds.HOLLOW_STALKER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.HOLLOW_STALKER_DEATH;
	}
}