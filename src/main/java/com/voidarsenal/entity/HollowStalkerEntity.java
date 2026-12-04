package com.voidarsenal.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import com.voidarsenal.entity.stalker.StalkerAnimationControllers;
import com.voidarsenal.entity.stalker.StalkerCombat;
import com.voidarsenal.entity.stalker.StalkerDeathHandler;
import com.voidarsenal.entity.stalker.StalkerGoalRegistrar;
import com.voidarsenal.entity.stalker.StalkerLowLightAmbience;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;

public class HollowStalkerEntity extends Monster implements GeoEntity {
	private static final double DESIGN_FOLLOW_RANGE = 24.0D;
	private static int forceCombatForTestsDepth;
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private boolean dying;
	private int deathAnimTicks;
	private int lungeVisualTicks;
	private int lungeVfxSequence;
	private int attackActionTicks;
	private int groundSlamCooldown;
	private int tendrilWhipCooldown;
	private int blinkAmbushCooldown;
	private Vec3 lastBlinkFrom;
	private DamageSource pendingDeathSource;

	public static void beginForceCombatForTests() {
		forceCombatForTestsDepth++;
	}

	public static void endForceCombatForTests() {
		if (forceCombatForTestsDepth > 0) {
			forceCombatForTestsDepth--;
		}
	}

	public static boolean isForceCombatForTestsActive() {
		return forceCombatForTestsDepth > 0;
	}

	public HollowStalkerEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		MobAttributeFixes.pinFollowRange(this, DESIGN_FOLLOW_RANGE);
		this.blinkAmbushCooldown = this.random.nextInt(StalkerCombat.BLINK_AMBUSH_COOLDOWN / 3);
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
	public void refreshDimensions() {
		super.refreshDimensions();
		MobAttributeFixes.pinFollowRange(this, DESIGN_FOLLOW_RANGE);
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
		StalkerDeathHandler.tickDeath(this);
		StalkerCombat.tick(this);
		StalkerLowLightAmbience.tick(this);
	}

	public int getAttackActionTicks() {
		return this.attackActionTicks;
	}

	public void setAttackActionTicks(int attackActionTicks) {
		this.attackActionTicks = attackActionTicks;
	}

	public int getGroundSlamCooldown() {
		return this.groundSlamCooldown;
	}

	public void setGroundSlamCooldown(int groundSlamCooldown) {
		this.groundSlamCooldown = groundSlamCooldown;
	}

	public int getTendrilWhipCooldown() {
		return this.tendrilWhipCooldown;
	}

	public void setTendrilWhipCooldown(int tendrilWhipCooldown) {
		this.tendrilWhipCooldown = tendrilWhipCooldown;
	}

	public int getBlinkAmbushCooldown() {
		return this.blinkAmbushCooldown;
	}

	public void setBlinkAmbushCooldown(int blinkAmbushCooldown) {
		this.blinkAmbushCooldown = blinkAmbushCooldown;
	}

	public Vec3 getLastBlinkFrom() {
		return this.lastBlinkFrom;
	}

	public void setLastBlinkFrom(Vec3 lastBlinkFrom) {
		this.lastBlinkFrom = lastBlinkFrom;
	}

	public void beginLungeVisuals(int ticks) {
		this.lungeVisualTicks = ticks;
		StalkerSynchedData.setLunging(this, true);
	}

	public int getLungeVisualTicks() {
		return this.lungeVisualTicks;
	}

	public int nextLungeVfxSequence() {
		return ++this.lungeVfxSequence;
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
		return super.hurtServer(level, source, amount);
	}

	public void beginDying(DamageSource source) {
		this.dying = true;
		this.deathAnimTicks = 0;
		this.pendingDeathSource = source;
		StalkerSynchedData.setDying(this, true);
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
		return this.dying || StalkerSynchedData.isDying(this);
	}

	public int getDeathAnimTicks() {
		return this.deathAnimTicks;
	}

	public void setDeathAnimTicks(int deathAnimTicks) {
		this.deathAnimTicks = deathAnimTicks;
	}

	public int getHurtAnimTicksRemaining() {
		return this.hurtTime;
	}

	public boolean isFrozenByLook() {
		return StalkerSynchedData.isFrozenByLook(this);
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