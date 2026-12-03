package com.voidarsenal.network;

import com.voidarsenal.VoidArsenalMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record StalkerVfxS2CPayload(int entityId) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<StalkerVfxS2CPayload> TYPE = new CustomPacketPayload.Type<>(
		Identifier.fromNamespaceAndPath(VoidArsenalMod.MOD_ID, "stalker_vfx")
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, StalkerVfxS2CPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT,
		StalkerVfxS2CPayload::entityId,
		StalkerVfxS2CPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}