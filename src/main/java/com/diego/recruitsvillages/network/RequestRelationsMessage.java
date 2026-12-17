/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.network.OpenRelationsMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public class RequestRelationsMessage {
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

    public static void handle(RequestRelationsMessage m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null || !player.isCreative()) {
                return;
            }
            ServerLevel level = player.serverLevel();
            RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)OpenRelationsMessage.build(level, m.factionId, true));
        });
        ctx.get().setPacketHandled(true);
    }
}

