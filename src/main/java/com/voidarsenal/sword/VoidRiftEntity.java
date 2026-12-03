package com.voidarsenal.sword;

import com.voidarsenal.item.ModItems;
import com.voidarsenal.particle.ModParticles;
import com.voidarsenal.particle.ParticleCounts;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class VoidRiftEntity extends Entity {
	public static final int MAX_LIFE = 40;
	public static final float RIFT_DAMAGE = 6.0F;
	private static final double HALF_WIDTH = 1.25D;
	private static final double HALF_HEIGHT = 1.0D;
	private static final double HALF_DEPTH = 0.75D;

	private int life = MAX_LIFE;
	private UUID ownerId;
	private final Set<Integer> hitCooldown = new HashSet<>();

	public VoidRiftEntity(EntityType<? extends VoidRiftEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	public VoidRiftEntity(Level level, ServerPlayer owner, Vec3 center, Vec3 forward) {
		this(VoidRiftRegistration.VOID_RIFT, level);
		this.ownerId = owner.getUUID();
		this.setPos(center.x, center.y, center.z);
		this.setYRot(owner.getYRot());
		this.setYHeadRot(owner.getYRot());
		Vec3 look = forward.normalize();
		this.setDeltaMovement(look.scale(0.01D));
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			return;
		}
		this.life--;
		if (this.life <= 0) {
			this.discard();
			return;
		}

		ServerLevel serverLevel = (ServerLevel) this.level();
		Vec3 look = this.getLookAngle().normalize();
		Vec3 center = this.position().add(look.scale(1.0D));
		AABB box = new AABB(
			center.x - HALF_WIDTH,
			center.y - HALF_HEIGHT,
			center.z - HALF_DEPTH,
			center.x + HALF_WIDTH,
			center.y + HALF_HEIGHT,
			center.z + HALF_DEPTH
		);

		ParticleOptions particle = ModParticles.VOID_MOTE;
		serverLevel.sendParticles(
			particle,
			center.x,
			center.y,
			center.z,
			ParticleCounts.scaled(6),
			HALF_WIDTH * 0.5D,
			HALF_HEIGHT * 0.4D,
			HALF_DEPTH * 0.5D,
			0.02D
		);

		ServerPlayer owner = findOwner(serverLevel);
		if (owner == null) {
			return;
		}

		ItemStack main = owner.getMainHandItem();
		ItemStack off = owner.getOffhandItem();
		boolean holdingSword = main.is(ModItems.VOID_SWORD) || off.is(ModItems.VOID_SWORD);
		if (!holdingSword) {
			return;
		}

		DamageSource attack = serverLevel.damageSources().playerAttack(owner);
		for (LivingEntity living : serverLevel.getEntitiesOfClass(LivingEntity.class, box)) {
			if (living == owner || !living.isAlive()) {
				continue;
			}
			int id = living.getId();
			if (this.hitCooldown.contains(id)) {
				continue;
			}
			this.hitCooldown.add(id);
			living.hurtServer(serverLevel, attack, RIFT_DAMAGE);
			applyProcEffect(living, owner);
			VoidSwordNetworking.broadcastProc(serverLevel, living.position(), owner.getId(), living.getId());
		}
	}

	private ServerPlayer findOwner(ServerLevel level) {
		if (this.ownerId == null) {
			return null;
		}
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(this.ownerId);
		if (player != null && player.level() == level) {
			return player;
		}
		return null;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt("Life", this.life);
		if (this.ownerId != null) {
			output.putString("Owner", this.ownerId.toString());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		this.life = input.getIntOr("Life", MAX_LIFE);
		input.getString("Owner").ifPresent(value -> this.ownerId = UUID.fromString(value));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	static void applyProcEffect(LivingEntity target, ServerPlayer attacker) {
		if (attacker.getRandom().nextBoolean()) {
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
		} else {
			target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 0));
		}
	}

	@Override
	public boolean isPickable() {
		return false;
	}
}