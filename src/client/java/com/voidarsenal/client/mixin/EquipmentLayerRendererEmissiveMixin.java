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
	@WrapOperation(
		method = "renderLayers",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;")
	)
	private RenderType voidarsenal$emissiveRenderType(Identifier texture, Operation<RenderType> original) {
		if (texture.getPath().contains("_emissive")) {
			return RenderTypes.entityTranslucentEmissive(texture);
		}
		return original.call(texture);
	}
}