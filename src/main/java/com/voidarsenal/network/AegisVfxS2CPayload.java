package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AegisVfxS2CPayload(int playerId, double x, double y, double z) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<AegisVfxS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "aegis_vfx")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, AegisVfxS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT,
		AegisVfxS2CPayload::playerId,
		ByteBufCodecs.DOUBLE,
		AegisVfxS2CPayload::x,
		ByteBufCodecs.DOUBLE,
		AegisVfxS2CPayload::y,
		ByteBufCodecs.DOUBLE,
		AegisVfxS2CPayload::z,
		AegisVfxS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}