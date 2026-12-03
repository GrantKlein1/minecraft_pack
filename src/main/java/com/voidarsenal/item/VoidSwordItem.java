package com.voidarsenal.item;

import com.voidarsenal.sword.VoidSwordAbilities;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class VoidSwordItem extends Item {
	public static final int USE_DURATION = 72000;

	public VoidSwordItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		if (level.isClientSide || !(entity instanceof ServerPlayer player)) {
			return;
		}
		int ticksUsing = this.getUseDuration(stack, entity) - timeLeft;
		VoidSwordAbilities.onReleaseUse(player, ticksUsing);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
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