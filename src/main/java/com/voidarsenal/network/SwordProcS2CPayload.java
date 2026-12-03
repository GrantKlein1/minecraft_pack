package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SwordProcS2CPayload(int attackerId, int targetId) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SwordProcS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "sword_proc")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, SwordProcS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT,
		SwordProcS2CPayload::attackerId,
		ByteBufCodecs.VAR_INT,
		SwordProcS2CPayload::targetId,
		SwordProcS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}