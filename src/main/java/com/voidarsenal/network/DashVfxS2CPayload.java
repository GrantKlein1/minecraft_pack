package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record DashVfxS2CPayload(int entityId, double x, double y, double z) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<DashVfxS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "dash_vfx")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, DashVfxS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT,
		DashVfxS2CPayload::entityId,
		ByteBufCodecs.DOUBLE,
		DashVfxS2CPayload::x,
		ByteBufCodecs.DOUBLE,
		DashVfxS2CPayload::y,
		ByteBufCodecs.DOUBLE,
		DashVfxS2CPayload::z,
		DashVfxS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}