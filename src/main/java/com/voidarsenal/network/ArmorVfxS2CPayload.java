package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ArmorVfxS2CPayload(int entityId, String material) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ArmorVfxS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "armor_vfx")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, ArmorVfxS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT,
		ArmorVfxS2CPayload::entityId,
		ByteBufCodecs.stringUtf8(32),
		ArmorVfxS2CPayload::material,
		ArmorVfxS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}