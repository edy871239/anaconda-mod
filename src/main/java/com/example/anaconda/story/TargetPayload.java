package com.example.anaconda.story;

import com.example.anaconda.AnacondaMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** O servidor envia ao cliente para onde a bússola deve apontar. */
public record TargetPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<TargetPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "target"));
    public static final StreamCodec<ByteBuf, TargetPayload> CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, TargetPayload::pos, TargetPayload::new);

    @Override
    public Type<TargetPayload> type() {
        return TYPE;
    }
}
