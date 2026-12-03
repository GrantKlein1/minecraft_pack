package com.voidarsenal.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererEmissiveMixin {
	private static final String RENDER_LAYERS =
		"renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V";

	@WrapOperation(
		method = RENDER_LAYERS,
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"
		),
		require = 0
	)
	private RenderType voidarsenal$emissiveCutout(Identifier texture, Operation<RenderType> original) {
		if (texture.getPath().contains("_emissive")) {
			return RenderTypes.entityTranslucentEmissive(texture);
		}
		return original.call(texture);
	}

	@WrapOperation(
		method = RENDER_LAYERS,
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"
		),
		require = 0
	)
	private RenderType voidarsenal$emissiveCutoutGlint(Identifier texture, Operation<RenderType> original) {
		if (texture.getPath().contains("_emissive")) {
			return RenderTypes.entityTranslucentEmissive(texture);
		}
		return original.call(texture);
	}
}