package com.radiologistics.create.network;

import com.radiologistics.create.Radiologistics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record LinkRequestPacket(boolean offhand, BlockPos from, BlockPos to, List<BlockPos> mounts) implements CustomPacketPayload {
    public static final Type<LinkRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "link_request"));

    public static final StreamCodec<FriendlyByteBuf, LinkRequestPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, LinkRequestPacket::offhand,
        BlockPos.STREAM_CODEC, LinkRequestPacket::from,
        BlockPos.STREAM_CODEC, LinkRequestPacket::to,
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(64)), LinkRequestPacket::mounts,
        LinkRequestPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
