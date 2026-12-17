/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageScreenData;
import com.diego.recruitsvillages.player.PlayerFactionService;
import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.world.RecruitsDiplomacyManager;
import com.talhanation.recruits.world.RecruitsGroup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public final class RequestWarMessage {
    private final UUID targetVillageId;
    private final List<String> groups;
    private final List<UUID> supportVillageIds;

    public RequestWarMessage(UUID targetVillageId, List<String> groups, List<UUID> supportVillageIds) {
        this.targetVillageId = targetVillageId;
        this.groups = groups;
        this.supportVillageIds = supportVillageIds;
    }

    public static void encode(RequestWarMessage m, FriendlyByteBuf buf) {
        buf.m_130077_(m.targetVillageId);
        buf.m_130130_(m.groups.size());
        for (String g : m.groups) {
            buf.m_130070_(g);
        }
        buf.m_130130_(m.supportVillageIds.size());
        for (UUID id : m.supportVillageIds) {
            buf.m_130077_(id);
        }
    }

    public static RequestWarMessage decode(FriendlyByteBuf buf) {
        UUID target = buf.m_130259_();
        int gN = buf.m_130242_();
        ArrayList<String> groups = new ArrayList<String>(gN);
        for (int i = 0; i < gN; ++i) {
            groups.add(buf.m_130277_());
        }
        int sN = buf.m_130242_();
        ArrayList<UUID> support = new ArrayList<UUID>(sN);
        for (int i = 0; i < sN; ++i) {
            support.add(buf.m_130259_());
        }
        return new RequestWarMessage(target, groups, support);
    }

    public static void handle(RequestWarMessage m, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            HashSet<UUID> support;
            boolean started;
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            ServerLevel level = player.m_284548_();
            LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
            FactionData own = PlayerFactionService.factionOfPlayer(level, player);
            if (own == null) {
                player.m_213846_((Component)Component.m_237113_((String)"You must be a member of a faction to request war.").m_130940_(ChatFormatting.RED));
                return;
            }
            FactionData target = data.getFaction(m.targetVillageId);
            if (target == null) {
                return;
            }
            if (target.getFactionId().equals(own.getFactionId())) {
                return;
            }
            if (RequestWarMessage.isAlly(own.getStringID(), target.getStringID())) {
                player.m_213846_((Component)Component.m_237113_((String)"You can't declare war on an ally.").m_130940_(ChatFormatting.RED));
                return;
            }
            HashSet<UUID> groupUuids = new HashSet<UUID>();
            if (RecruitEvents.recruitsGroupsManager != null) {
                for (String name : m.groups) {
                    RecruitsGroup g = RecruitEvents.recruitsGroupsManager.getPlayersGroupByName((Player)player, name);
                    if (g == null) continue;
                    groupUuids.add(g.getUUID());
                }
            }
            if (!(started = WarManager.declareWar(level, own, target, player, groupUuids, support = new HashSet<UUID>(m.supportVillageIds)))) {
                player.m_213846_((Component)Component.m_237113_((String)"Can't declare war right now \u2014 a war may already be under way, or you were repelled from this target recently.").m_130940_(ChatFormatting.RED));
            }
            RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)VillageScreenData.build(level, data, own, true, player));
        });
        ctx.setPacketHandled(true);
    }

    private static boolean isAlly(String teamA, String teamB) {
        if (FactionEvents.recruitsDiplomacyManager == null || teamA == null || teamB == null || teamA.isEmpty() || teamB.isEmpty()) {
            return false;
        }
        return FactionEvents.recruitsDiplomacyManager.getRelation(teamA, teamB) == RecruitsDiplomacyManager.DiplomacyStatus.ALLY;
    }
}

