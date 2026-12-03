package com.voidarsenal.item;

import com.voidarsenal.sword.VoidSwordAbilities;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

public class VoidSwordItem extends Item {
	public static final int USE_DURATION = 72000;

	public VoidSwordItem(Item.Properties properties) {
		super(VoidSwordItemProperties.apply(properties));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		if (!level.isClientSide() && entity instanceof ServerPlayer player) {
			int ticksUsing = this.getUseDuration(stack, entity) - timeLeft;
			VoidSwordAbilities.onReleaseUse(player, ticksUsing);
		}
		return true;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BOW;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (attacker.getRandom().nextFloat() < 0.25F) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
		}
		if (attacker instanceof ServerPlayer player) {
			VoidSwordAbilities.onMeleeHit(target, player);
		}
	}
}