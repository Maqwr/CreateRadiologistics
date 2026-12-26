package com.radiologistics.create.network;

import com.radiologistics.create.Radiologistics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record LinkActivityPacket(BlockPos computerPos, List<BlockPos> modules) implements CustomPacketPayload {
    public static final Type<LinkActivityPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "link_activity"));

    public static final StreamCodec<FriendlyByteBuf, LinkActivityPacket> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, LinkActivityPacket::computerPos,
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(256)), LinkActivityPacket::modules,
        LinkActivityPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
