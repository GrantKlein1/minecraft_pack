package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record DashRequestC2SPayload() implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<DashRequestC2SPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "dash_request")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, DashRequestC2SPayload> CODEC = StreamCodec.unit(new DashRequestC2SPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}