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
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

public class OpenRelationsMessage {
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
        rows.sort(Comparator.comparingInt(r -> -r.recruits).thenComparing(r -> r.name));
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
        buf.m_130130_(m.factions.size());
        for (FactionRow r : m.factions) {
            buf.m_130077_(r.id);
            buf.m_130070_(r.name);
            buf.m_130079_(r.banner);
            buf.m_130130_(r.recruits);
            buf.m_130130_(r.villages);
            buf.writeBoolean(r.playerFaction);
        }
        buf.writeBoolean(m.detailId != null);
        if (m.detailId != null) {
            buf.m_130077_(m.detailId);
        }
        buf.m_130130_(m.roster.size());
        for (OpenVillageScreenMessage.RecruitInfo ri : m.roster) {
            buf.m_130070_(ri.typeId);
            buf.m_130130_(ri.level);
            for (String id : ri.armourIds) {
                buf.m_130070_(id);
            }
            buf.m_130070_(ri.weaponId);
            buf.writeBoolean(ri.leader);
            buf.m_130130_(ri.role);
            buf.writeInt(ri.party);
            buf.m_130070_(ri.title);
        }
        buf.m_130130_(m.relations.size());
        for (OpenVillageScreenMessage.RelationInfo rel : m.relations) {
            buf.m_130070_(rel.name);
            buf.m_130079_(rel.banner);
            buf.m_130130_(rel.status);
            buf.writeInt(rel.score);
            buf.writeInt(rel.theirScore);
            buf.m_130130_(rel.modifiers.size());
            for (OpenVillageScreenMessage.ModifierInfo mi : rel.modifiers) {
                buf.m_130070_(mi.label);
                buf.writeInt(mi.value);
            }
        }
        buf.writeInt(m.allyScore);
        buf.writeInt(m.enemyScore);
        buf.writeBoolean(m.refresh);
    }

    public static OpenRelationsMessage decode(FriendlyByteBuf buf) {
        int n = buf.m_130242_();
        ArrayList<FactionRow> rows = new ArrayList<FactionRow>(n);
        for (int i = 0; i < n; ++i) {
            rows.add(new FactionRow(buf.m_130259_(), buf.m_130277_(), buf.m_130260_(), buf.m_130242_(), buf.m_130242_(), buf.readBoolean()));
        }
        UUID detailId = buf.readBoolean() ? buf.m_130259_() : null;
        int rn = buf.m_130242_();
        ArrayList<OpenVillageScreenMessage.RecruitInfo> roster = new ArrayList<OpenVillageScreenMessage.RecruitInfo>(rn);
        for (int i = 0; i < rn; ++i) {
            String type = buf.m_130277_();
            int level = buf.m_130242_();
            String[] armour = new String[4];
            for (int k = 0; k < 4; ++k) {
                armour[k] = buf.m_130277_();
            }
            roster.add(new OpenVillageScreenMessage.RecruitInfo(type, level, armour, buf.m_130277_(), buf.readBoolean(), buf.m_130242_(), buf.readInt(), buf.m_130277_()));
        }
        int cn = buf.m_130242_();
        ArrayList<OpenVillageScreenMessage.RelationInfo> relations = new ArrayList<OpenVillageScreenMessage.RelationInfo>(cn);
        for (int i = 0; i < cn; ++i) {
            String name = buf.m_130277_();
            CompoundTag banner = buf.m_130260_();
            int status = buf.m_130242_();
            int score = buf.readInt();
            int theirScore = buf.readInt();
            int mn = buf.m_130242_();
            ArrayList<OpenVillageScreenMessage.ModifierInfo> mods = new ArrayList<OpenVillageScreenMessage.ModifierInfo>(mn);
            for (int j = 0; j < mn; ++j) {
                mods.add(new OpenVillageScreenMessage.ModifierInfo(buf.m_130277_(), buf.readInt()));
            }
            relations.add(new OpenVillageScreenMessage.RelationInfo(name, banner, status, score, theirScore, mods));
        }
        return new OpenRelationsMessage(rows, detailId, roster, relations, buf.readInt(), buf.readInt(), buf.readBoolean());
    }

    public static void handle(OpenRelationsMessage m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientHooks.openRelationsScreen(m);
            }
        });
        ctx.get().setPacketHandled(true);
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
}

