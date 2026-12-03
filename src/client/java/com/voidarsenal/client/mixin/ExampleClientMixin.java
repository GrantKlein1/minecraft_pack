package com.voidarsenal.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidarsenal.client.sword.VoidSwordSwingTransforms;
import com.voidarsenal.item.ModItems;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ExampleClientMixin {
	@Inject(
		method = "renderArmWithItem",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;II)V",
			shift = At.Shift.BEFORE
		)
	)
	private void voidarsenal$voidSwordExtraSwing(
		AbstractClientPlayer player,
		float partialTick,
		float pitch,
		InteractionHand hand,
		float swingProgress,
		ItemStack item,
		float equippedProgress,
		PoseStack poseStack,
		SubmitNodeCollector nodeCollector,
		int packedLight,
		CallbackInfo ci
	) {
		if (swingProgress > 0.001F && item.is(ModItems.VOID_SWORD)) {
			VoidSwordSwingTransforms.applyExtraSwingRotation(poseStack, swingProgress);
		}
	}
}