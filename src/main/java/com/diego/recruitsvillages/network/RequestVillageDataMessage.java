
    public static final CustomPacketPayload.Type<RequestVillageDataMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "request_village_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestVillageDataMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), RequestVillageDataMessage::decode);
/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageScreenData;
import com.diego.recruitsvillages.player.PlayerFactionService;
import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public final class RequestVillageDataMessage implements CustomPacketPayload {
    private final UUID villageId;

    public RequestVillageDataMessage(UUID villageId) {
        this.villageId = villageId;
    }

    public static void encode(RequestVillageDataMessage m, FriendlyByteBuf buf) {
        buf.writeUUID(m.villageId);
    }

    public static RequestVillageDataMessage decode(FriendlyByteBuf buf) {
        return new RequestVillageDataMessage(buf.readUUID());
    }

    public static void handle(RequestVillageDataMessage m, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
            FactionData faction = data.getFaction(m.villageId);
            if (faction == null || !RequestVillageDataMessage.mayView(level, player, faction)) {
                return;
            }
            RVNetwork.sendTo(player, VillageScreenData.build(level, data, faction, true, player));
        });

    }

    private static boolean mayView(ServerLevel level, ServerPlayer player, FactionData faction) {
        if (player.isCreative()) {
            return true;
        }
        FactionData own = PlayerFactionService.factionOfPlayer(level, player);
        if (own != null && RequestVillageDataMessage.sameFaction(own, faction)) {
            return true;
        }
        FactionData here = PlayerFactionService.nearestVillage(level, player);
        return here != null && RequestVillageDataMessage.sameFaction(here, faction);
    }

    private static boolean sameFaction(FactionData a, FactionData b) {
        return a.getFactionId().equals(b.getFactionId());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

