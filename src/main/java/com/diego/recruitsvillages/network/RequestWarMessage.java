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

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public final class RequestWarMessage implements CustomPacketPayload {
    private static final int MAX_GROUPS = 128;
    private static final int MAX_GROUP_NAME_LENGTH = 64;
    private static final int MAX_SUPPORT_VILLAGES = 256;
    public static final CustomPacketPayload.Type<RequestWarMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "request_war"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestWarMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), RequestWarMessage::decode);

private final UUID targetVillageId;
    private final List<String> groups;
    private final List<UUID> supportVillageIds;

    public RequestWarMessage(UUID targetVillageId, List<String> groups, List<UUID> supportVillageIds) {
        this.targetVillageId = targetVillageId;
        this.groups = groups;
        this.supportVillageIds = supportVillageIds;
    }

    public static void encode(RequestWarMessage m, FriendlyByteBuf buf) {
        buf.writeUUID(m.targetVillageId);
        buf.writeVarInt(m.groups.size());
        for (String g : m.groups) {
            buf.writeUtf(g);
        }
        buf.writeVarInt(m.supportVillageIds.size());
        for (UUID id : m.supportVillageIds) {
            buf.writeUUID(id);
        }
    }

    public static RequestWarMessage decode(FriendlyByteBuf buf) {
        UUID target = buf.readUUID();
        int gN = buf.readVarInt();
        if (gN < 0 || gN > MAX_GROUPS) {
            throw new IllegalArgumentException("Invalid request-war group count: " + gN);
        }
        ArrayList<String> groups = new ArrayList<String>(gN);
        for (int i = 0; i < gN; ++i) {
            groups.add(buf.readUtf(MAX_GROUP_NAME_LENGTH));
        }
        int sN = buf.readVarInt();
        if (sN < 0 || sN > MAX_SUPPORT_VILLAGES) {
            throw new IllegalArgumentException("Invalid request-war support-village count: " + sN);
        }
        ArrayList<UUID> support = new ArrayList<UUID>(sN);
        for (int i = 0; i < sN; ++i) {
            support.add(buf.readUUID());
        }
        return new RequestWarMessage(target, groups, support);
    }

    public static void handle(RequestWarMessage m, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            HashSet<UUID> support;
            boolean started;
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) {
                return;
            }
            ServerLevel level = player.level();
            LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
            FactionData own = PlayerFactionService.factionOfPlayer(level, player);
            if (own == null) {
                player.sendSystemMessage((Component)Component.literal((String)"You must be a member of a faction to request war.").withStyle(ChatFormatting.RED));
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
                player.sendSystemMessage((Component)Component.literal((String)"You can't declare war on an ally.").withStyle(ChatFormatting.RED));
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
                player.sendSystemMessage((Component)Component.literal((String)"Can't declare war right now \u2014 a war may already be under way, or you were repelled from this target recently.").withStyle(ChatFormatting.RED));
            }
            RVNetwork.sendTo(player, VillageScreenData.build(level, data, own, true, player));
        });

    }

    private static boolean isAlly(String teamA, String teamB) {
        if (FactionEvents.recruitsDiplomacyManager == null || teamA == null || teamB == null || teamA.isEmpty() || teamB.isEmpty()) {
            return false;
        }
        return FactionEvents.recruitsDiplomacyManager.getRelation(teamA, teamB) == RecruitsDiplomacyManager.DiplomacyStatus.ALLY;
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

