package com.diego.recruitsvillages.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class RVNetwork {
    private RVNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(DefendWarMessage.TYPE, DefendWarMessage.STREAM_CODEC, DefendWarMessage::handle);
        registrar.playToServer(HireFromScreenMessage.TYPE, HireFromScreenMessage.STREAM_CODEC, HireFromScreenMessage::handle);
        registrar.playToServer(RequestRelationsMessage.TYPE, RequestRelationsMessage.STREAM_CODEC, RequestRelationsMessage::handle);
        registrar.playToServer(RequestVillageDataMessage.TYPE, RequestVillageDataMessage.STREAM_CODEC, RequestVillageDataMessage::handle);
        registrar.playToServer(RequestWarMessage.TYPE, RequestWarMessage.STREAM_CODEC, RequestWarMessage::handle);

        registrar.playToClient(OpenGuideMessage.TYPE, OpenGuideMessage.STREAM_CODEC);
        registrar.playToClient(OpenRelationsMessage.TYPE, OpenRelationsMessage.STREAM_CODEC);
        registrar.playToClient(OpenVillageScreenMessage.TYPE, OpenVillageScreenMessage.STREAM_CODEC);
        registrar.playToClient(VillageMarkersMessage.TYPE, VillageMarkersMessage.STREAM_CODEC);
    }

    public static void sendTo(ServerPlayer player, CustomPacketPayload message) {
        PacketDistributor.sendToPlayer(player, message);
    }

    public static void sendToAll(CustomPacketPayload message) {
        PacketDistributor.sendToAllPlayers(message);
    }
}
