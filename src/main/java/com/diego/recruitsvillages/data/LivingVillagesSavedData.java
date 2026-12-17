/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.data.FactionData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class LivingVillagesSavedData
extends SavedData {
    public static final String DATA_NAME = "recruitsvillages_factions";
    public static final int CURRENT_DATA_VERSION = 2;
    private final Map<UUID, FactionData> factions = new LinkedHashMap<UUID, FactionData>();
    private final Set<Long> processedRegions = new HashSet<Long>();
    private long elapsedSteps;
    private static final int BATTLE_LOG_MAX = 20;
    private static final int BATTLE_LOG_PER_FACTION = 20;
    private final List<BattleRecord> battleLog = new ArrayList<BattleRecord>();
    private final List<Betrayal> betrayals = new ArrayList<Betrayal>();

    public static LivingVillagesSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.m_129783_();
        return (LivingVillagesSavedData)overworld.m_8895_().m_164861_(LivingVillagesSavedData::load, LivingVillagesSavedData::new, DATA_NAME);
    }

    public static LivingVillagesSavedData get(ServerLevel level) {
        return LivingVillagesSavedData.get(level.m_7654_());
    }

    public Collection<FactionData> getFactions() {
        return this.factions.values();
    }

    @Nullable
    public FactionData getFaction(UUID id) {
        return this.factions.get(id);
    }

    public void putFaction(FactionData faction) {
        this.factions.put(faction.getId(), faction);
        this.m_77762_();
    }

    @Nullable
    public FactionData removeFaction(UUID id) {
        FactionData removed = this.factions.remove(id);
        if (removed != null) {
            this.m_77762_();
        }
        return removed;
    }

    public int size() {
        return this.factions.size();
    }

    public long getElapsedSteps() {
        return this.elapsedSteps;
    }

    public void tickElapsed() {
        ++this.elapsedSteps;
        this.m_77762_();
    }

    public static long regionKey(int regionX, int regionZ) {
        return (long)regionX << 32 | (long)regionZ & 0xFFFFFFFFL;
    }

    public boolean isRegionProcessed(int regionX, int regionZ) {
        return this.processedRegions.contains(LivingVillagesSavedData.regionKey(regionX, regionZ));
    }

    public void markRegionProcessed(int regionX, int regionZ) {
        if (this.processedRegions.add(LivingVillagesSavedData.regionKey(regionX, regionZ))) {
            this.m_77762_();
        }
    }

    public void logBattle(BattleRecord record) {
        this.battleLog.add(record);
        while (this.battleLog.size() > 20) {
            this.battleLog.remove(0);
        }
        this.m_77762_();
    }

    public void recordBetrayal(UUID victim, UUID betrayer, long gameTime) {
        this.betrayals.removeIf(bt -> bt.victim().equals(victim) && bt.betrayer().equals(betrayer));
        this.betrayals.add(new Betrayal(victim, betrayer, gameTime));
        this.m_77762_();
    }

    public long betrayedAt(UUID victim, UUID betrayer) {
        for (Betrayal bt : this.betrayals) {
            if (!bt.victim().equals(victim) || !bt.betrayer().equals(betrayer)) continue;
            return bt.gameTime();
        }
        return -1L;
    }

    public List<BattleRecord> battlesFor(UUID factionId) {
        ArrayList<BattleRecord> out = new ArrayList<BattleRecord>();
        for (int i = this.battleLog.size() - 1; i >= 0 && out.size() < 20; --i) {
            if (!this.battleLog.get(i).involves(factionId)) continue;
            out.add(this.battleLog.get(i));
        }
        return out;
    }

    public FactionData getCapital(FactionData v) {
        if (v.isCapital()) {
            return v;
        }
        FactionData capital = this.factions.get(v.getCapitalId());
        return capital != null ? capital : v;
    }

    public List<FactionData> getFactionVillages(FactionData v) {
        UUID capitalId = this.getCapital(v).getId();
        ArrayList<FactionData> members = new ArrayList<FactionData>();
        for (FactionData f : this.factions.values()) {
            if (!f.getFactionId().equals(capitalId)) continue;
            members.add(f);
        }
        return members;
    }

    public CompoundTag m_7176_(CompoundTag tag) {
        tag.m_128405_("DataVersion", 2);
        ListTag list = new ListTag();
        for (FactionData f : this.factions.values()) {
            list.add((Object)f.toNBT());
        }
        tag.m_128365_("Factions", (Tag)list);
        long[] regions = new long[this.processedRegions.size()];
        int i = 0;
        for (long key : this.processedRegions) {
            regions[i++] = key;
        }
        tag.m_128388_("ProcessedRegions", regions);
        ListTag battles = new ListTag();
        for (BattleRecord r : this.battleLog) {
            battles.add((Object)r.toNBT());
        }
        tag.m_128365_("BattleLog", (Tag)battles);
        ListTag betrayed = new ListTag();
        for (Betrayal bt : this.betrayals) {
            CompoundTag t = new CompoundTag();
            t.m_128362_("Victim", bt.victim());
            t.m_128362_("Betrayer", bt.betrayer());
            t.m_128356_("At", bt.gameTime());
            betrayed.add((Object)t);
        }
        tag.m_128365_("Betrayals", (Tag)betrayed);
        tag.m_128356_("ElapsedSteps", this.elapsedSteps);
        return tag;
    }

    public static LivingVillagesSavedData load(CompoundTag tag) {
        int version;
        int n = version = tag.m_128441_("DataVersion") ? tag.m_128451_("DataVersion") : 0;
        if (version != 2) {
            tag = LivingVillagesSavedData.migrate(tag, version);
        }
        LivingVillagesSavedData data = new LivingVillagesSavedData();
        ListTag list = tag.m_128437_("Factions", 10);
        for (int i = 0; i < list.size(); ++i) {
            FactionData f = FactionData.fromNBT(list.m_128728_(i));
            data.factions.put(f.getId(), f);
        }
        for (long key : tag.m_128467_("ProcessedRegions")) {
            data.processedRegions.add(key);
        }
        ListTag battles = tag.m_128437_("BattleLog", 10);
        for (int i = 0; i < battles.size(); ++i) {
            data.battleLog.add(BattleRecord.fromNBT(battles.m_128728_(i)));
        }
        ListTag betrayed = tag.m_128437_("Betrayals", 10);
        for (int i = 0; i < betrayed.size(); ++i) {
            CompoundTag t = betrayed.m_128728_(i);
            data.betrayals.add(new Betrayal(t.m_128342_("Victim"), t.m_128342_("Betrayer"), t.m_128454_("At")));
        }
        data.elapsedSteps = tag.m_128454_("ElapsedSteps");
        return data;
    }

    private static CompoundTag migrate(CompoundTag tag, int fromVersion) {
        RecruitsVillages.LOGGER.info("Migrating Living Villages data from version {} to {}", (Object)fromVersion, (Object)2);
        if (fromVersion < 2) {
            LivingVillagesSavedData.shiftWeaponTiersForGold(tag);
        }
        return tag;
    }

    private static void shiftWeaponTiersForGold(CompoundTag tag) {
        ListTag factions = tag.m_128437_("Factions", 10);
        int moved = 0;
        for (int i = 0; i < factions.size(); ++i) {
            ListTag roster = factions.m_128728_(i).m_128437_("Roster", 10);
            for (int j = 0; j < roster.size(); ++j) {
                int tier;
                CompoundTag unit = roster.m_128728_(j);
                if (!unit.m_128441_("WeaponTier") || (tier = unit.m_128451_("WeaponTier")) < 2) continue;
                unit.m_128405_("WeaponTier", tier + 1);
                ++moved;
            }
        }
        if (moved > 0) {
            RecruitsVillages.LOGGER.info("Re-graded {} soldier(s)' weapons for the new gold tier", (Object)moved);
        }
    }

    public record Betrayal(UUID victim, UUID betrayer, long gameTime) {
    }

    public static final class BattleRecord {
        public final long gameTime;
        public final UUID attackerFactionId;
        public final String attackerName;
        public final UUID defenderFactionId;
        public final String defenderName;
        public final boolean attackerWon;
        public final int attackerLost;
        public final int defenderLost;
        public final List<Side> attackerVillages;
        public final List<Side> defenderVillages;

        public BattleRecord(long gameTime, UUID attackerFactionId, String attackerName, UUID defenderFactionId, String defenderName, boolean attackerWon, int attackerLost, int defenderLost, List<Side> attackerVillages, List<Side> defenderVillages) {
            this.gameTime = gameTime;
            this.attackerFactionId = attackerFactionId;
            this.attackerName = attackerName;
            this.defenderFactionId = defenderFactionId;
            this.defenderName = defenderName;
            this.attackerWon = attackerWon;
            this.attackerLost = attackerLost;
            this.defenderLost = defenderLost;
            this.attackerVillages = attackerVillages;
            this.defenderVillages = defenderVillages;
        }

        public boolean involves(UUID factionId) {
            return this.attackerFactionId.equals(factionId) || this.defenderFactionId.equals(factionId);
        }

        CompoundTag toNBT() {
            CompoundTag t = new CompoundTag();
            t.m_128356_("Time", this.gameTime);
            t.m_128362_("AtkId", this.attackerFactionId);
            t.m_128359_("AtkName", this.attackerName);
            t.m_128362_("DefId", this.defenderFactionId);
            t.m_128359_("DefName", this.defenderName);
            t.m_128379_("AtkWon", this.attackerWon);
            t.m_128405_("AtkLost", this.attackerLost);
            t.m_128405_("DefLost", this.defenderLost);
            t.m_128365_("AtkVillages", (Tag)BattleRecord.sidesToNBT(this.attackerVillages));
            t.m_128365_("DefVillages", (Tag)BattleRecord.sidesToNBT(this.defenderVillages));
            return t;
        }

        private static ListTag sidesToNBT(List<Side> sides) {
            ListTag list = new ListTag();
            for (Side s : sides) {
                CompoundTag st = new CompoundTag();
                st.m_128359_("Name", s.name);
                st.m_128405_("N", s.committed);
                list.add((Object)st);
            }
            return list;
        }

        private static List<Side> sidesFromNBT(CompoundTag t, String key) {
            ArrayList<Side> out = new ArrayList<Side>();
            ListTag list = t.m_128437_(key, 10);
            for (int i = 0; i < list.size(); ++i) {
                CompoundTag st = list.m_128728_(i);
                out.add(new Side(st.m_128461_("Name"), st.m_128451_("N")));
            }
            return out;
        }

        static BattleRecord fromNBT(CompoundTag t) {
            return new BattleRecord(t.m_128454_("Time"), t.m_128342_("AtkId"), t.m_128461_("AtkName"), t.m_128342_("DefId"), t.m_128461_("DefName"), t.m_128471_("AtkWon"), t.m_128451_("AtkLost"), t.m_128451_("DefLost"), BattleRecord.sidesFromNBT(t, "AtkVillages"), BattleRecord.sidesFromNBT(t, "DefVillages"));
        }

        public static final class Side {
            public final String name;
            public final int committed;

            public Side(String name, int committed) {
                this.name = name;
                this.committed = committed;
            }
        }
    }
}

