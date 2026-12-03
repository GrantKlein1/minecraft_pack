package com.voidarsenal.client.sword;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;

import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class VoidSwordSwingTransforms {
	private VoidSwordSwingTransforms() {
	}

	public static void applyExtraSwingRotation(PoseStack poseStack, float swingProgress) {
		if (swingProgress <= 0.001F) {
			return;
		}
		float[] rot = VoidSwordSwingKeyframes.sample(swingProgress);
		Quaternionf rotation = new Quaternionf().rotateXYZ(
			(float) Math.toRadians(rot[0]),
			(float) Math.toRadians(rot[1]),
			(float) Math.toRadians(rot[2])
		);
		poseStack.mulPose(new Transformation(new Vector3f(), rotation, new Vector3f(1.0F, 1.0F, 1.0F), new Quaternionf()));
	}
}