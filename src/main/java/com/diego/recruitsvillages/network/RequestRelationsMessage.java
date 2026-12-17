/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.network.OpenRelationsMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import java.util.UUID;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public class RequestRelationsMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestRelationsMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "request_relations"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestRelationsMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), RequestRelationsMessage::decode);

    @Nullable
    public final UUID factionId;

    public RequestRelationsMessage(@Nullable UUID factionId) {
        this.factionId = factionId;
    }

    public static void encode(RequestRelationsMessage m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.factionId != null);
        if (m.factionId != null) {
            buf.writeUUID(m.factionId);
        }
    }

    public static RequestRelationsMessage decode(FriendlyByteBuf buf) {
        return new RequestRelationsMessage(buf.readBoolean() ? buf.readUUID() : null);
    }

    public static void handle(RequestRelationsMessage m, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null || !player.isCreative()) {
                return;
            }
            ServerLevel level = player.serverLevel();
            RVNetwork.sendTo(player, OpenRelationsMessage.build(level, m.factionId, true));
        });

    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

