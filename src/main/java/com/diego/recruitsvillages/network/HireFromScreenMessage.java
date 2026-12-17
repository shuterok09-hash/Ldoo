/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageScreenData;
import com.diego.recruitsvillages.player.PlayerFactionService;
import com.diego.recruitsvillages.sim.Economy;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class HireFromScreenMessage {
    private final String type;
    private final String group;

    public HireFromScreenMessage(String type, String group) {
        this.type = type;
        this.group = group;
    }

    public static void encode(HireFromScreenMessage m, FriendlyByteBuf buf) {
        buf.writeUtf(m.type);
        buf.writeUtf(m.group);
    }

    public static HireFromScreenMessage decode(FriendlyByteBuf buf) {
        return new HireFromScreenMessage(buf.readUtf(), buf.readUtf());
    }

    public static void handle(HireFromScreenMessage m, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
            FactionData own = PlayerFactionService.factionOfPlayer(level, player);
            if (own == null) {
                player.sendSystemMessage((Component)Component.literal((String)"You must be a member of a faction to hire.").withStyle(ChatFormatting.RED));
                return;
            }
            String full = Economy.resolveRecruit(m.type);
            if (full == null) {
                return;
            }
            int cost = Economy.recruitCost(full);
            int hired = PlayerFactionService.hire(player, level, own, full, 1, m.group);
            if (hired > 0) {
                level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
                player.sendSystemMessage((Component)Component.literal((String)("Hired a " + m.type + " for " + cost + " emeralds.")).withStyle(ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage((Component)Component.literal((String)("Not enough emeralds to hire a " + m.type + " (" + cost + " needed).")).withStyle(ChatFormatting.RED));
            }
            RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)VillageScreenData.build(level, data, own, true, player));
        });
        ctx.setPacketHandled(true);
    }
}

