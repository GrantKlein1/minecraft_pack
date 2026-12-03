package com.voidarsenal.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.voidarsenal.client.dawnblade.DawnbladeSwingTransforms;
import com.voidarsenal.client.sword.VoidSwordSwingTransforms;
import com.voidarsenal.item.ModItems;

import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class ExampleClientMixin {
	@Inject(
		method = "submitArmWithItem",
		at = @At(
			value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
			shift = At.Shift.AFTER
		),
		require = 0
	)
	private void voidarsenal$voidSwordExtraSwing(
		PlayerRenderState playerState,
		FirstPersonHandsAndItemsRenderState state,
		float partialTicks,
		float xRot,
		InteractionHand hand,
		float attack,
		ItemStack itemStack,
		float inverseArmHeight,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		CallbackInfo ci
	) {
		if (attack > 0.001F && itemStack.is(ModItems.VOID_SWORD)) {
			VoidSwordSwingTransforms.applyExtraSwingRotation(poseStack, attack);
		}
		if (attack > 0.001F && itemStack.is(ModItems.DAWNBLADE)) {
			DawnbladeSwingTransforms.applyExtraSwingRotation(poseStack, attack);
		}
	}
}