package com.voidarsenal.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import com.voidarsenal.entity.stalker.StalkerAnimationControllers;
import com.voidarsenal.entity.stalker.StalkerCombat;
import com.voidarsenal.entity.stalker.StalkerDeathHandler;
import com.voidarsenal.entity.stalker.StalkerGoalRegistrar;
import com.voidarsenal.entity.stalker.StalkerSynchedData;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
	private int lungeVisualTicks;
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
		StalkerAnimationControllers.register(this, controllers);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getHurtAnimTicksRemaining() > 0) {
			int ticks = this.getHurtAnimTicksRemaining() - 1;
			this.getEntityData().set(StalkerSynchedData.HURT_ANIM_TICKS, ticks);
		}
		StalkerDeathHandler.tickDeath(this);
		StalkerCombat.tickLungeVisuals(this);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, LivingEntity target) {
		return StalkerCombat.performMeleeAttack(this, level, target);
	}

	public boolean superDoHurtTarget(ServerLevel level, LivingEntity target) {
		return super.doHurtTarget(level, target);
	}

	public void beginLungeVisuals(int ticks) {
		this.lungeVisualTicks = ticks;
		this.getEntityData().set(StalkerSynchedData.LUNGING, true);
	}

	public int getLungeVisualTicks() {
		return this.lungeVisualTicks;
	}

	public void setLungeVisualTicks(int lungeVisualTicks) {
		this.lungeVisualTicks = lungeVisualTicks;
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