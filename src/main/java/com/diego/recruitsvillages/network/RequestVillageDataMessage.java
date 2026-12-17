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
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RequestVillageDataMessage {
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

    public static void handle(RequestVillageDataMessage m, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
            FactionData faction = data.getFaction(m.villageId);
            if (faction == null || !RequestVillageDataMessage.mayView(level, player, faction)) {
                return;
            }
            RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)VillageScreenData.build(level, data, faction, true, player));
        });
        ctx.setPacketHandled(true);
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
}

