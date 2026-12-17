/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;


import net.minecraft.core.UUIDUtil;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.saveddata.SavedData;

public class LivingVillagesSavedData
extends SavedData {
    public static final String DATA_NAME = "recruitsvillages_factions";
    public static final int CURRENT_DATA_VERSION = 2;
    private static final SavedDataType<LivingVillagesSavedData> DATA_TYPE = new SavedDataType<>(
            Identifier.withDefaultNamespace(DATA_NAME),
            LivingVillagesSavedData::new,
            CompoundTag.CODEC.xmap(
                    LivingVillagesSavedData::load,
                    data -> data.save(new CompoundTag())
            )
    );
    private final Map<UUID, FactionData> factions = new LinkedHashMap<UUID, FactionData>();
    private final Set<Long> processedRegions = new HashSet<Long>();
    private long elapsedSteps;
    private static final int BATTLE_LOG_MAX = 20;
    private static final int BATTLE_LOG_PER_FACTION = 20;
    private final List<BattleRecord> battleLog = new ArrayList<BattleRecord>();
    private final List<Betrayal> betrayals = new ArrayList<Betrayal>();

    public static LivingVillagesSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(DATA_TYPE);
    }

    public static LivingVillagesSavedData get(ServerLevel level) {
        return LivingVillagesSavedData.get(level.getServer());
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
        this.setDirty();
    }

    @Nullable
    public FactionData removeFaction(UUID id) {
        FactionData removed = this.factions.remove(id);
        if (removed != null) {
            this.setDirty();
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
        this.setDirty();
    }

    public static long regionKey(int regionX, int regionZ) {
        return (long)regionX << 32 | (long)regionZ & 0xFFFFFFFFL;
    }

    public boolean isRegionProcessed(int regionX, int regionZ) {
        return this.processedRegions.contains(LivingVillagesSavedData.regionKey(regionX, regionZ));
    }

    public void markRegionProcessed(int regionX, int regionZ) {
        if (this.processedRegions.add(LivingVillagesSavedData.regionKey(regionX, regionZ))) {
            this.setDirty();
        }
    }

    public void logBattle(BattleRecord record) {
        this.battleLog.add(record);
        while (this.battleLog.size() > 20) {
            this.battleLog.remove(0);
        }
        this.setDirty();
    }

    public void recordBetrayal(UUID victim, UUID betrayer, long gameTime) {
        this.betrayals.removeIf(bt -> bt.victim().equals(victim) && bt.betrayer().equals(betrayer));
        this.betrayals.add(new Betrayal(victim, betrayer, gameTime));
        this.setDirty();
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

    public CompoundTag save(CompoundTag tag) {
        tag.putInt("DataVersion", 2);
        ListTag list = new ListTag();
        for (FactionData f : this.factions.values()) {
            list.add(f.toNBT());
        }
        tag.put("Factions", (Tag)list);
        long[] regions = new long[this.processedRegions.size()];
        int i = 0;
        for (long key : this.processedRegions) {
            regions[i++] = key;
        }
        tag.putLongArray("ProcessedRegions", regions);
        ListTag battles = new ListTag();
        for (BattleRecord r : this.battleLog) {
            battles.add(r.toNBT());
        }
        tag.put("BattleLog", (Tag)battles);
        ListTag betrayed = new ListTag();
        for (Betrayal bt : this.betrayals) {
            CompoundTag t = new CompoundTag();
            t.putIntArray("Victim", UUIDUtil.uuidToIntArray(bt.victim()));
            t.putIntArray("Betrayer", UUIDUtil.uuidToIntArray(bt.betrayer()));
            t.putLong("At", bt.gameTime());
            betrayed.add(t);
        }
        tag.put("Betrayals", (Tag)betrayed);
        tag.putLong("ElapsedSteps", this.elapsedSteps);
        return tag;
    }

    public static LivingVillagesSavedData load(CompoundTag tag) {
        int version;
        int n = version = tag.contains("DataVersion") ? tag.getIntOr("DataVersion", 0) : 0;
        if (version != 2) {
            tag = LivingVillagesSavedData.migrate(tag, version);
        }
        LivingVillagesSavedData data = new LivingVillagesSavedData();
        ListTag list = tag.getListOrEmpty("Factions");
        for (int i = 0; i < list.size(); ++i) {
            FactionData f = FactionData.fromNBT(list.getCompoundOrEmpty(i));
            data.factions.put(f.getId(), f);
        }
        for (long key : tag.getLongArray("ProcessedRegions").orElse(new long[0]).orElse(new long[0])) {
            data.processedRegions.add(key);
        }
        ListTag battles = tag.getListOrEmpty("BattleLog");
        for (int i = 0; i < battles.size(); ++i) {
            data.battleLog.add(BattleRecord.fromNBT(battles.getCompoundOrEmpty(i)));
        }
        ListTag betrayed = tag.getListOrEmpty("Betrayals");
        for (int i = 0; i < betrayed.size(); ++i) {
            CompoundTag t = betrayed.getCompoundOrEmpty(i);
            data.betrayals.add(new Betrayal(UUIDUtil.uuidFromIntArray(t.getIntArray("Victim").orElse(new int[0]).orElse(new int[4])), UUIDUtil.uuidFromIntArray(t.getIntArray("Betrayer").orElse(new int[0]).orElse(new int[4])), t.getLongOr("At", 0L)));
        }
        data.elapsedSteps = tag.getLongOr("ElapsedSteps", 0L);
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
        ListTag factions = tag.getListOrEmpty("Factions");
        int moved = 0;
        for (int i = 0; i < factions.size(); ++i) {
            ListTag roster = factions.getCompoundOrEmpty(i).getListOrEmpty("Roster");
            for (int j = 0; j < roster.size(); ++j) {
                int tier;
                CompoundTag unit = roster.getCompoundOrEmpty(j);
                if (!unit.contains("WeaponTier") || (tier = unit.getIntOr("WeaponTier", 0)) < 2) continue;
                unit.putInt("WeaponTier", tier + 1);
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
            t.putLong("Time", this.gameTime);
            t.putIntArray("AtkId", UUIDUtil.uuidToIntArray(this.attackerFactionId));
            t.putString("AtkName", this.attackerName);
            t.putIntArray("DefId", UUIDUtil.uuidToIntArray(this.defenderFactionId));
            t.putString("DefName", this.defenderName);
            t.putBoolean("AtkWon", this.attackerWon);
            t.putInt("AtkLost", this.attackerLost);
            t.putInt("DefLost", this.defenderLost);
            t.put("AtkVillages", (Tag)BattleRecord.sidesToNBT(this.attackerVillages));
            t.put("DefVillages", (Tag)BattleRecord.sidesToNBT(this.defenderVillages));
            return t;
        }

        private static ListTag sidesToNBT(List<Side> sides) {
            ListTag list = new ListTag();
            for (Side s : sides) {
                CompoundTag st = new CompoundTag();
                st.putString("Name", s.name);
                st.putInt("N", s.committed);
                list.add(st);
            }
            return list;
        }

        private static List<Side> sidesFromNBT(CompoundTag t, String key) {
            ArrayList<Side> out = new ArrayList<Side>();
            ListTag list = t.getListOrEmpty(key);
            for (int i = 0; i < list.size(); ++i) {
                CompoundTag st = list.getCompoundOrEmpty(i);
                out.add(new Side(st.getStringOr("Name", ""), st.getIntOr("N", 0)));
            }
            return out;
        }

        static BattleRecord fromNBT(CompoundTag t) {
            return new BattleRecord(t.getLongOr("Time", 0L), UUIDUtil.uuidFromIntArray(t.getIntArray("AtkId").orElse(new int[0]).orElse(new int[4])), t.getStringOr("AtkName", ""), UUIDUtil.uuidFromIntArray(t.getIntArray("DefId").orElse(new int[0]).orElse(new int[4])), t.getStringOr("DefName", ""), t.getBooleanOr("AtkWon", false), t.getIntOr("AtkLost", 0), t.getIntOr("DefLost", 0), BattleRecord.sidesFromNBT(t, "AtkVillages"), BattleRecord.sidesFromNBT(t, "DefVillages"));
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

