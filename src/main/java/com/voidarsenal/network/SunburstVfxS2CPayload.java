package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SunburstVfxS2CPayload(double x, double y, double z, int playerId) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SunburstVfxS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "sunburst_vfx")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, SunburstVfxS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.DOUBLE,
		SunburstVfxS2CPayload::x,
		ByteBufCodecs.DOUBLE,
		SunburstVfxS2CPayload::y,
		ByteBufCodecs.DOUBLE,
		SunburstVfxS2CPayload::z,
		ByteBufCodecs.VAR_INT,
		SunburstVfxS2CPayload::playerId,
		SunburstVfxS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}