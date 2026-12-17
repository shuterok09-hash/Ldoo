/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.client.ClientHooks;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public class OpenGuideMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenGuideMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "open_guide"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuideMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), OpenGuideMessage::decode);

    public final boolean creative;

    public OpenGuideMessage(boolean creative) {
        this.creative = creative;
    }

    public static void encode(OpenGuideMessage msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.creative);
    }

    public static OpenGuideMessage decode(FriendlyByteBuf buf) {
        return new OpenGuideMessage(buf.readBoolean());
    }

    public static void handle(OpenGuideMessage msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHooks.openGuide(msg.creative);
            }
        });

    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

