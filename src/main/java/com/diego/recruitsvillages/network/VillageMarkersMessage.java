/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.client.ClientHooks;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public class VillageMarkersMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VillageMarkersMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "village_markers"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VillageMarkersMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), VillageMarkersMessage::decode);

    public static final byte KIND_CAPITAL = 0;
    public static final byte KIND_VILLAGE = 1;
    public final List<Marker> markers;

    public VillageMarkersMessage(List<Marker> markers) {
        this.markers = markers;
    }

    public static VillageMarkersMessage of(ServerLevel level) {
        ArrayList<Marker> out = new ArrayList<Marker>();
        LivingVillagesSavedData store = LivingVillagesSavedData.get(level);
        int minWar = (Integer)RecruitsVillagesConfig.WAR_MIN_RECRUITS.get();
        for (FactionData v : store.getFactions()) {
            if (v.isPlayerFaction()) continue;
            int power = v.getRecruitCount();
            boolean capital = v.isCapital() && power >= minWar;
            out.add(new Marker(v.getCenterPos().getX() >> 4, v.getCenterPos().getZ() >> 4, capital ? (byte)0 : 1, power));
        }
        return new VillageMarkersMessage(out);
    }

    public static void encode(VillageMarkersMessage msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.markers.size());
        for (Marker m : msg.markers) {
            buf.writeVarInt(m.chunkX());
            buf.writeVarInt(m.chunkZ());
            buf.writeByte((int)m.kind());
            buf.writeVarInt(m.power());
        }
    }

    public static VillageMarkersMessage decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        ArrayList<Marker> markers = new ArrayList<Marker>(count);
        for (int i = 0; i < count; ++i) {
            markers.add(new Marker(buf.readVarInt(), buf.readVarInt(), buf.readByte(), buf.readVarInt()));
        }
        return new VillageMarkersMessage(markers);
    }

    public static void handle(VillageMarkersMessage msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHooks.acceptMarkers(msg);
            }
        });

    }

    public record Marker(int chunkX, int chunkZ, byte kind, int power) {
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

