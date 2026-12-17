/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.network.DefendWarMessage;
import com.diego.recruitsvillages.network.HireFromScreenMessage;
import com.diego.recruitsvillages.network.OpenGuideMessage;
import com.diego.recruitsvillages.network.OpenRelationsMessage;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.network.RequestRelationsMessage;
import com.diego.recruitsvillages.network.RequestVillageDataMessage;
import com.diego.recruitsvillages.network.RequestWarMessage;
import com.diego.recruitsvillages.network.VillageMarkersMessage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class RVNetwork {
    private static final String PROTOCOL = "1";
    public static SimpleChannel CHANNEL;

    public static void register() {
        CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("recruitsvillages", "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        int id = 0;
        CHANNEL.registerMessage(id++, OpenVillageScreenMessage.class, OpenVillageScreenMessage::encode, OpenVillageScreenMessage::decode, OpenVillageScreenMessage::handle);
        CHANNEL.registerMessage(id++, RequestVillageDataMessage.class, RequestVillageDataMessage::encode, RequestVillageDataMessage::decode, RequestVillageDataMessage::handle);
        CHANNEL.registerMessage(id++, RequestWarMessage.class, RequestWarMessage::encode, RequestWarMessage::decode, RequestWarMessage::handle);
        CHANNEL.registerMessage(id++, HireFromScreenMessage.class, HireFromScreenMessage::encode, HireFromScreenMessage::decode, HireFromScreenMessage::handle);
        CHANNEL.registerMessage(id++, DefendWarMessage.class, DefendWarMessage::encode, DefendWarMessage::decode, DefendWarMessage::handle);
        CHANNEL.registerMessage(id++, VillageMarkersMessage.class, VillageMarkersMessage::encode, VillageMarkersMessage::decode, VillageMarkersMessage::handle);
        CHANNEL.registerMessage(id++, OpenGuideMessage.class, OpenGuideMessage::encode, OpenGuideMessage::decode, OpenGuideMessage::handle);
        CHANNEL.registerMessage(id++, OpenRelationsMessage.class, OpenRelationsMessage::encode, OpenRelationsMessage::decode, OpenRelationsMessage::handle);
        CHANNEL.registerMessage(id++, RequestRelationsMessage.class, RequestRelationsMessage::encode, RequestRelationsMessage::decode, RequestRelationsMessage::handle);
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendToAll(Object message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }

    private RVNetwork() {
    }
}

