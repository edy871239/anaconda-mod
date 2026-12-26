package com.example.anaconda.story;

import com.example.anaconda.AnacondaMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** O cliente avisa ao servidor qual destino foi escolhido no menu do localizador. */
public record ChooseTargetPayload(int target) implements CustomPacketPayload {
    public static final Type<ChooseTargetPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "choose_target"));
    public static final StreamCodec<ByteBuf, ChooseTargetPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ChooseTargetPayload::target, ChooseTargetPayload::new);

    @Override
    public Type<ChooseTargetPayload> type() {
        return TYPE;
    }
}
