package com.radiologistics.create.network;

import com.radiologistics.create.Radiologistics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CableCutPacket(BlockPos computer, BlockPos module) implements CustomPacketPayload {
    public static final Type<CableCutPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "cable_cut"));

    public static final StreamCodec<FriendlyByteBuf, CableCutPacket> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, CableCutPacket::computer,
        BlockPos.STREAM_CODEC, CableCutPacket::module,
        CableCutPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
