package com.voidarsenal.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import com.voidarsenal.entity.sentinel.SentinelAnimationControllers;
import com.voidarsenal.entity.sentinel.SentinelCombat;
import com.voidarsenal.entity.sentinel.SentinelGoalRegistrar;
import com.voidarsenal.entity.sentinel.SentinelSynchedData;
import com.voidarsenal.item.ModItems;
import com.voidarsenal.sound.ModSounds;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class HaloSentinelEntity extends PathfinderMob implements GeoEntity {
	/** When non-null, overrides the overworld clock day/night branch in {@link #canFightNow()}. */
	public static Boolean forceDaytimeForTests;
	private static int forceDaytimeForTestsDepth;

	public static void beginForceDaytimeForTests() {
		forceDaytimeForTestsDepth++;
	}

	public static void endForceDaytimeForTests() {
		if (forceDaytimeForTestsDepth > 0) {
			forceDaytimeForTestsDepth--;
		}
	}

	public static boolean isForceDaytimeForTestsActive() {
		return forceDaytimeForTestsDepth > 0 || Boolean.TRUE.equals(forceDaytimeForTests);
	}

	private static final double DESIGN_FOLLOW_RANGE = 24.0D;
	private int daytimeProvokerEntityId = -1;
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private int beamCooldown;
	private int meleeCooldown;

	public HaloSentinelEntity(EntityType<? extends HaloSentinelEntity> type, Level level) {
		super(type, level);
		MobAttributeFixes.pinFollowRange(this, DESIGN_FOLLOW_RANGE);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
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
		SentinelSynchedData.define(builder);
	}

	@Override
	protected void registerGoals() {
		SentinelGoalRegistrar.register(this);
	}

	public void addSentinelGoals(int priorityStart, Goal... goals) {
		int priority = priorityStart;
		for (Goal goal : goals) {
			this.goalSelector.addGoal(priority++, goal);
		}
	}

	public void addSentinelTargets(Goal... goals) {
		int priority = 1;
		for (Goal goal : goals) {
			this.targetSelector.addGoal(priority++, goal);
		}
	}

	public GoalSelector getGoalSelector() {
		return this.goalSelector;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		SentinelAnimationControllers.register(this, controllers);
	}

	@Override
	public void tick() {
		super.tick();
		SentinelCombat.tick(this);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.getEntity() instanceof Player player && (player.getMainHandItem().is(ModItems.VOID_SWORD) || player.getOffhandItem().is(ModItems.VOID_SWORD))) {
			amount *= 2.0F;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (canFightNow() && source.getEntity() instanceof Player player) {
			this.daytimeProvokerEntityId = player.getId();
			this.setTarget(player);
		}
		return hurt;
	}

	public int getDaytimeProvokerEntityId() {
		return this.daytimeProvokerEntityId;
	}

	public void clearDaytimeProvoker() {
		this.daytimeProvokerEntityId = -1;
	}

	public boolean canFightNow() {
		if (forceDaytimeForTestsDepth > 0) {
			return true;
		}
		if (forceDaytimeForTests != null) {
			return forceDaytimeForTests;
		}
		Level level = this.level();
		if (!level.dimensionType().hasSkyLight()) {
			return false;
		}
		return level.getOverworldClockTime() < 13000L;
	}

	@Override
	public void refreshDimensions() {
		super.refreshDimensions();
		MobAttributeFixes.pinFollowRange(this, DESIGN_FOLLOW_RANGE);
	}

	public int getBeamCooldown() {
		return this.beamCooldown;
	}

	public void setBeamCooldown(int beamCooldown) {
		this.beamCooldown = beamCooldown;
	}

	public int getMeleeCooldown() {
		return this.meleeCooldown;
	}

	public void setMeleeCooldown(int meleeCooldown) {
		this.meleeCooldown = meleeCooldown;
	}

	public boolean isBeamCasting() {
		return SentinelSynchedData.isBeamCasting(this);
	}

	public void setBeamCasting(boolean value) {
		SentinelSynchedData.setBeamCasting(this, value);
	}

	@Override
	public boolean fireImmune() {
		return true;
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