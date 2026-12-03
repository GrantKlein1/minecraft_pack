package com.voidarsenal.client.sword;

import com.mojang.math.Axis;

import com.mojang.blaze3d.vertex.PoseStack;

public final class VoidSwordSwingTransforms {
	private VoidSwordSwingTransforms() {
	}

	public static void applyExtraSwingRotation(PoseStack poseStack, float swingProgress) {
		if (swingProgress <= 0.001F) {
			return;
		}
		float[] rot = VoidSwordSwingKeyframes.sample(swingProgress);
		poseStack.mulPose(Axis.XP.rotationDegrees(rot[0]));
		poseStack.mulPose(Axis.YP.rotationDegrees(rot[1]));
		poseStack.mulPose(Axis.ZP.rotationDegrees(rot[2]));
	}
}