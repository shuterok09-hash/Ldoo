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
import net.minecraftforge.network.PacketDistributor;

public final class HireFromScreenMessage {
    private final String type;
    private final String group;

    public HireFromScreenMessage(String type, String group) {
        this.type = type;
        this.group = group;
    }

    public static void encode(HireFromScreenMessage m, FriendlyByteBuf buf) {
        buf.m_130070_(m.type);
        buf.m_130070_(m.group);
    }

    public static HireFromScreenMessage decode(FriendlyByteBuf buf) {
        return new HireFromScreenMessage(buf.m_130277_(), buf.m_130277_());
    }

    public static void handle(HireFromScreenMessage m, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            ServerLevel level = player.m_284548_();
            LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
            FactionData own = PlayerFactionService.factionOfPlayer(level, player);
            if (own == null) {
                player.m_213846_((Component)Component.m_237113_((String)"You must be a member of a faction to hire.").m_130940_(ChatFormatting.RED));
                return;
            }
            String full = Economy.resolveRecruit(m.type);
            if (full == null) {
                return;
            }
            int cost = Economy.recruitCost(full);
            int hired = PlayerFactionService.hire(player, level, own, full, 1, m.group);
            if (hired > 0) {
                level.m_5594_(null, player.m_20183_(), SoundEvents.f_11871_, SoundSource.PLAYERS, 0.7f, 1.2f);
                player.m_213846_((Component)Component.m_237113_((String)("Hired a " + m.type + " for " + cost + " emeralds.")).m_130940_(ChatFormatting.GREEN));
            } else {
                player.m_213846_((Component)Component.m_237113_((String)("Not enough emeralds to hire a " + m.type + " (" + cost + " needed).")).m_130940_(ChatFormatting.RED));
            }
            RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)VillageScreenData.build(level, data, own, true, player));
        });
        ctx.setPacketHandled(true);
    }
}

