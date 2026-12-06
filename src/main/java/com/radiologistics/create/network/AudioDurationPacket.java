package com.radiologistics.create.network;

import com.radiologistics.create.Radiologistics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record AudioDurationPacket(BlockPos pos, double durationSeconds) implements CustomPacketPayload {
    public static final Type<AudioDurationPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "audio_duration"));

    public static final StreamCodec<FriendlyByteBuf, AudioDurationPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeBlockPos(pkt.pos());
            buf.writeDouble(pkt.durationSeconds());
        },
        buf -> new AudioDurationPacket(buf.readBlockPos(), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}