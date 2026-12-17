/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.client.ClientHooks;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.network.VillageScreenData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public class OpenRelationsMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenRelationsMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "open_relations"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenRelationsMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), OpenRelationsMessage::decode);

public final List<FactionRow> factions;
    @Nullable
    public final UUID detailId;
    public final List<OpenVillageScreenMessage.RecruitInfo> roster;
    public final List<OpenVillageScreenMessage.RelationInfo> relations;
    public final int allyScore;
    public final int enemyScore;
    public final boolean refresh;

    public OpenRelationsMessage(List<FactionRow> factions, @Nullable UUID detailId, List<OpenVillageScreenMessage.RecruitInfo> roster, List<OpenVillageScreenMessage.RelationInfo> relations, int allyScore, int enemyScore, boolean refresh) {
        this.factions = factions;
        this.detailId = detailId;
        this.roster = roster;
        this.relations = relations;
        this.allyScore = allyScore;
        this.enemyScore = enemyScore;
        this.refresh = refresh;
    }

    public static OpenRelationsMessage build(ServerLevel level, @Nullable UUID detailFor, boolean refresh) {
        FactionData detail;
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        ArrayList<FactionRow> rows = new ArrayList<FactionRow>();
        for (FactionData f : data.getFactions()) {
            if (!f.isCapital()) continue;
            List<FactionData> villages = data.getFactionVillages(f);
            int recruits = 0;
            for (FactionData v : villages) {
                recruits += v.getRecruitCount();
            }
            rows.add(new FactionRow(f.getId(), f.getName(), f.getBannerData(), recruits, villages.size(), f.isPlayerFaction()));
        }
        rows.sort(Comparator.comparingInt((FactionRow r) -> -r.recruits).thenComparing(r -> r.name));
        ArrayList<OpenVillageScreenMessage.RecruitInfo> roster = new ArrayList<OpenVillageScreenMessage.RecruitInfo>();
        ArrayList<OpenVillageScreenMessage.RelationInfo> relations = new ArrayList<OpenVillageScreenMessage.RelationInfo>();
        FactionData factionData = detail = detailFor == null ? null : data.getFaction(detailFor);
        if (detail != null) {
            for (FactionData v : data.getFactionVillages(detail)) {
                roster.addAll(VillageScreenData.rosterOf(level, v));
            }
            roster.sort(Comparator.comparingInt(r -> -r.level));
            relations.addAll(VillageScreenData.relationsFor(level, data, detail));
        }
        return new OpenRelationsMessage(rows, detail == null ? null : detail.getId(), roster, relations, (Integer)RecruitsVillagesConfig.REL_ALLY_SCORE.get(), (Integer)RecruitsVillagesConfig.REL_ENEMY_SCORE.get(), refresh);
    }

    public static void encode(OpenRelationsMessage m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.factions.size());
        for (FactionRow r : m.factions) {
            buf.writeUUID(r.id);
            buf.writeUtf(r.name);
            buf.writeNbt(r.banner);
            buf.writeVarInt(r.recruits);
            buf.writeVarInt(r.villages);
            buf.writeBoolean(r.playerFaction);
        }
        buf.writeBoolean(m.detailId != null);
        if (m.detailId != null) {
            buf.writeUUID(m.detailId);
        }
        buf.writeVarInt(m.roster.size());
        for (OpenVillageScreenMessage.RecruitInfo ri : m.roster) {
            buf.writeUtf(ri.typeId);
            buf.writeVarInt(ri.level);
            for (String id : ri.armourIds) {
                buf.writeUtf(id);
            }
            buf.writeUtf(ri.weaponId);
            buf.writeBoolean(ri.leader);
            buf.writeVarInt(ri.role);
            buf.writeInt(ri.party);
            buf.writeUtf(ri.title);
        }
        buf.writeVarInt(m.relations.size());
        for (OpenVillageScreenMessage.RelationInfo rel : m.relations) {
            buf.writeUtf(rel.name);
            buf.writeNbt(rel.banner);
            buf.writeVarInt(rel.status);
            buf.writeInt(rel.score);
            buf.writeInt(rel.theirScore);
            buf.writeVarInt(rel.modifiers.size());
            for (OpenVillageScreenMessage.ModifierInfo mi : rel.modifiers) {
                buf.writeUtf(mi.label);
                buf.writeInt(mi.value);
            }
        }
        buf.writeInt(m.allyScore);
        buf.writeInt(m.enemyScore);
        buf.writeBoolean(m.refresh);
    }

    public static OpenRelationsMessage decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        ArrayList<FactionRow> rows = new ArrayList<FactionRow>(n);
        for (int i = 0; i < n; ++i) {
            rows.add(new FactionRow(buf.readUUID(), buf.readUtf(), buf.readNbt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
        }
        UUID detailId = buf.readBoolean() ? buf.readUUID() : null;
        int rn = buf.readVarInt();
        ArrayList<OpenVillageScreenMessage.RecruitInfo> roster = new ArrayList<OpenVillageScreenMessage.RecruitInfo>(rn);
        for (int i = 0; i < rn; ++i) {
            String type = buf.readUtf();
            int level = buf.readVarInt();
            String[] armour = new String[4];
            for (int k = 0; k < 4; ++k) {
                armour[k] = buf.readUtf();
            }
            roster.add(new OpenVillageScreenMessage.RecruitInfo(type, level, armour, buf.readUtf(), buf.readBoolean(), buf.readVarInt(), buf.readInt(), buf.readUtf()));
        }
        int cn = buf.readVarInt();
        ArrayList<OpenVillageScreenMessage.RelationInfo> relations = new ArrayList<OpenVillageScreenMessage.RelationInfo>(cn);
        for (int i = 0; i < cn; ++i) {
            String name = buf.readUtf();
            CompoundTag banner = buf.readNbt();
            int status = buf.readVarInt();
            int score = buf.readInt();
            int theirScore = buf.readInt();
            int mn = buf.readVarInt();
            ArrayList<OpenVillageScreenMessage.ModifierInfo> mods = new ArrayList<OpenVillageScreenMessage.ModifierInfo>(mn);
            for (int j = 0; j < mn; ++j) {
                mods.add(new OpenVillageScreenMessage.ModifierInfo(buf.readUtf(), buf.readInt()));
            }
            relations.add(new OpenVillageScreenMessage.RelationInfo(name, banner, status, score, theirScore, mods));
        }
        return new OpenRelationsMessage(rows, detailId, roster, relations, buf.readInt(), buf.readInt(), buf.readBoolean());
    }

    public static void handle(OpenRelationsMessage m, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHooks.openRelationsScreen(m);
            }
        });

    }

    public static final class FactionRow {
        public final UUID id;
        public final String name;
        @Nullable
        public final CompoundTag banner;
        public final int recruits;
        public final int villages;
        public final boolean playerFaction;

        public FactionRow(UUID id, String name, @Nullable CompoundTag banner, int recruits, int villages, boolean playerFaction) {
            this.id = id;
            this.name = name;
            this.banner = banner;
            this.recruits = recruits;
            this.villages = villages;
            this.playerFaction = playerFaction;
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

