package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RadianceProcS2CPayload(double x, double y, double z, int attackerId, int targetId) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<RadianceProcS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "radiance_proc")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, RadianceProcS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.DOUBLE,
		RadianceProcS2CPayload::x,
		ByteBufCodecs.DOUBLE,
		RadianceProcS2CPayload::y,
		ByteBufCodecs.DOUBLE,
		RadianceProcS2CPayload::z,
		ByteBufCodecs.VAR_INT,
		RadianceProcS2CPayload::attackerId,
		ByteBufCodecs.VAR_INT,
		RadianceProcS2CPayload::targetId,
		RadianceProcS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}