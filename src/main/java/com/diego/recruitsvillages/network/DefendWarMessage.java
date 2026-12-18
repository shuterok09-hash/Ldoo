/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.world.RecruitsGroup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public final class DefendWarMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DefendWarMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "defend_war"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DefendWarMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), DefendWarMessage::decode);

    private static final int MAX_GROUPS = 128;
    private static final int MAX_GROUP_NAME_LENGTH = 64;
private final List<String> groups;

    public DefendWarMessage(List<String> groups) {
        this.groups = groups;
    }

    public static void encode(DefendWarMessage m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.groups.size());
        for (String g : m.groups) {
            buf.writeUtf(g);
        }
    }

    public static DefendWarMessage decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_GROUPS) {
            throw new IllegalArgumentException("Invalid defend-war group count: " + n);
        }
        ArrayList<String> groups = new ArrayList<String>(n);
        for (int i = 0; i < n; ++i) {
            groups.add(buf.readUtf(MAX_GROUP_NAME_LENGTH));
        }
        return new DefendWarMessage(groups);
    }

    public static void handle(DefendWarMessage m, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            boolean ok;
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) {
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
            if (!(ok = WarManager.joinDefenseWithGroups(player.level(), player, groupUuids))) {
                player.sendSystemMessage((Component)Component.literal((String)"There's no defence to join right now.").withStyle(ChatFormatting.RED));
            }
        });

    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

