
    public static final CustomPacketPayload.Type<OpenVillageScreenMessage> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruitsvillages", "open_village_screen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenVillageScreenMessage> STREAM_CODEC =
            StreamCodec.of((buf, value) -> encode(value, buf), OpenVillageScreenMessage::decode);
/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.client.ClientHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;

import net.minecraft.network.codec.StreamCodec;

import net.minecraft.resources.Identifier;

public final class OpenVillageScreenMessage implements CustomPacketPayload {
    public final String factionName;
    public final int openedIndex;
    public final boolean refresh;
    public final List<VillageInfo> villages;
    public final String currencyId;
    public final boolean member;
    public final List<BattleInfo> battleLog;
    public final List<RelationInfo> relations;
    public final int allyScore;
    public final int enemyScore;
    public final List<WarTargetInfo> warTargets;
    public final List<HireOptionInfo> hireOptions;
    public final List<String> groups;
    public final List<CommitGroupInfo> commitGroups;
    public final List<SupportVillageInfo> supportVillages;
    public final String warStage;
    public final int warCooldownSeconds;
    public final int warCooldownTotal;
    public final boolean defendPrompt;
    public final String defendVillage;

    public OpenVillageScreenMessage(String factionName, int openedIndex, boolean refresh, List<VillageInfo> villages, boolean member, List<BattleInfo> battleLog, List<RelationInfo> relations, int allyScore, int enemyScore, List<WarTargetInfo> warTargets, List<HireOptionInfo> hireOptions, List<String> groups, List<CommitGroupInfo> commitGroups, List<SupportVillageInfo> supportVillages, String warStage, int warCooldownSeconds, int warCooldownTotal, boolean defendPrompt, String defendVillage, String currencyId) {
        this.factionName = factionName;
        this.openedIndex = openedIndex;
        this.refresh = refresh;
        this.villages = villages;
        this.member = member;
        this.battleLog = battleLog;
        this.relations = relations;
        this.allyScore = allyScore;
        this.enemyScore = enemyScore;
        this.warTargets = warTargets;
        this.hireOptions = hireOptions;
        this.groups = groups;
        this.commitGroups = commitGroups;
        this.supportVillages = supportVillages;
        this.warStage = warStage;
        this.warCooldownSeconds = warCooldownSeconds;
        this.warCooldownTotal = warCooldownTotal;
        this.defendPrompt = defendPrompt;
        this.defendVillage = defendVillage;
        this.currencyId = currencyId;
    }

    public static OpenVillageScreenMessage asDefendPrompt(OpenVillageScreenMessage m, String village) {
        return new OpenVillageScreenMessage(m.factionName, m.openedIndex, m.refresh, m.villages, m.member, m.battleLog, m.relations, m.allyScore, m.enemyScore, m.warTargets, m.hireOptions, m.groups, m.commitGroups, m.supportVillages, m.warStage, m.warCooldownSeconds, m.warCooldownTotal, true, village, m.currencyId);
    }

    public static void encode(OpenVillageScreenMessage m, FriendlyByteBuf buf) {
        buf.writeUtf(m.factionName);
        buf.writeVarInt(m.openedIndex);
        buf.writeBoolean(m.refresh);
        buf.writeVarInt(m.villages.size());
        for (VillageInfo v : m.villages) {
            buf.writeUUID(v.id);
            buf.writeUtf(v.name);
            buf.writeBoolean(v.capital);
            buf.writeVarInt(v.civilians);
            buf.writeVarInt(v.jobless);
            buf.writeVarInt(v.recruits);
            buf.writeVarInt(v.capacity);
            buf.writeVarInt(v.emeralds);
            buf.writeVarInt(v.leather);
            for (int rate : v.taxRates) {
                buf.writeVarInt(rate);
            }
            buf.writeVarInt(v.taxProgress);
            buf.writeVarInt(v.taxInterval);
            buf.writeInt(v.taxEtaSeconds);
            buf.writeVarInt(v.workers.size());
            for (WorkerInfo w : v.workers) {
                buf.writeUtf(w.job);
                buf.writeUtf(w.itemId);
                buf.writeVarInt(w.count);
                buf.writeVarInt(w.level);
                buf.writeVarInt(w.xp);
                buf.writeVarInt(w.xpFloor);
                buf.writeInt(w.xpForNext);
            }
            buf.writeVarInt(v.materials.size());
            for (MaterialInfo m2 : v.materials) {
                buf.writeUtf(m2.itemId);
                buf.writeVarInt(m2.count);
            }
            buf.writeVarInt(v.stock.size());
            for (MaterialInfo m2 : v.stock) {
                buf.writeUtf(m2.itemId);
                buf.writeVarInt(m2.count);
            }
            buf.writeVarInt(v.maxTreasury);
            buf.writeVarInt(v.workBonus);
            buf.writeVarInt(v.roster.size());
            for (RecruitInfo r : v.roster) {
                buf.writeUtf(r.typeId);
                buf.writeVarInt(r.level);
                buf.writeVarInt(r.armourIds.length);
                for (String id : r.armourIds) {
                    buf.writeUtf(id);
                }
                buf.writeUtf(r.weaponId);
                buf.writeBoolean(r.leader);
                buf.writeVarInt(r.role);
                buf.writeInt(r.party);
                buf.writeUtf(r.title);
            }
            buf.writeUtf(v.buildType);
            buf.writeVarInt(v.buildProgress);
            buf.writeVarInt(v.buildThreshold);
            buf.writeVarInt(v.buildCost);
            buf.writeVarInt(v.buildChunkCost);
            buf.writeInt(v.buildEtaSeconds);
            buf.writeBoolean(v.buildBlocked);
            buf.writeVarInt(v.buildShortfall);
            buf.writeBoolean(v.buildNoSpace);
            buf.writeInt(v.houseLimit);
            buf.writeVarInt(v.builtTypes.size());
            for (String t : v.builtTypes) {
                buf.writeUtf(t);
            }
            buf.writeVarInt(v.harvestProgress);
            buf.writeVarInt(v.harvestInterval);
            buf.writeInt(v.harvestEtaSeconds);
            buf.writeBoolean(v.smith.present);
            buf.writeBoolean(v.smith.active);
            buf.writeVarInt(v.smith.ticks);
            buf.writeVarInt(v.smith.total);
            buf.writeVarInt(v.smith.stepTicks);
            buf.writeVarInt(v.smith.piece);
            buf.writeVarInt(v.smith.leather);
            buf.writeVarInt(v.smith.leatherPerSet);
            buf.writeBoolean(v.smith.allArmoured);
            buf.writeVarInt(v.popProgress);
            buf.writeVarInt(v.popInterval);
            buf.writeInt(v.popEtaSeconds);
            buf.writeBoolean(v.playerFaction);
        }
        buf.writeBoolean(m.member);
        buf.writeVarInt(m.battleLog.size());
        for (BattleInfo bi : m.battleLog) {
            buf.writeUtf(bi.opponent);
            buf.writeBoolean(bi.attacked);
            buf.writeBoolean(bi.won);
            buf.writeUtf(bi.attackerFaction);
            buf.writeUtf(bi.defenderFaction);
            buf.writeVarInt(bi.attackerLost);
            buf.writeVarInt(bi.defenderLost);
            buf.writeVarInt(bi.attackerVillages.size());
            Object object = bi.attackerVillages.iterator();
            while (object.hasNext()) {
                BattleInfo.Side s = (BattleInfo.Side)object.next();
                buf.writeUtf(s.name);
                buf.writeVarInt(s.committed);
            }
            buf.writeVarInt(bi.defenderVillages.size());
            for (BattleInfo.Side s : bi.defenderVillages) {
                buf.writeUtf(s.name);
                buf.writeVarInt(s.committed);
            }
        }
        buf.writeInt(m.allyScore);
        buf.writeInt(m.enemyScore);
        buf.writeVarInt(m.relations.size());
        for (RelationInfo ri : m.relations) {
            buf.writeUtf(ri.name);
            buf.writeNbt(ri.banner);
            buf.writeVarInt(ri.status);
            buf.writeInt(ri.score);
            buf.writeInt(ri.theirScore);
            buf.writeVarInt(ri.modifiers.size());
            for (ModifierInfo mi : ri.modifiers) {
                buf.writeUtf(mi.label);
                buf.writeInt(mi.value);
            }
        }
        buf.writeVarInt(m.warTargets.size());
        for (WarTargetInfo wt : m.warTargets) {
            buf.writeUUID(wt.villageId);
            buf.writeUtf(wt.villageName);
            buf.writeUtf(wt.factionName);
        }
        buf.writeVarInt(m.hireOptions.size());
        for (HireOptionInfo ho : m.hireOptions) {
            buf.writeUtf(ho.type);
            buf.writeUtf(ho.displayName);
            buf.writeVarInt(ho.cost);
        }
        buf.writeVarInt(m.groups.size());
        for (String g : m.groups) {
            buf.writeUtf(g);
        }
        buf.writeVarInt(m.commitGroups.size());
        for (CommitGroupInfo cg : m.commitGroups) {
            buf.writeUtf(cg.name);
            buf.writeVarInt(cg.count);
        }
        buf.writeVarInt(m.supportVillages.size());
        for (SupportVillageInfo sv : m.supportVillages) {
            buf.writeUUID(sv.id);
            buf.writeUtf(sv.name);
            buf.writeVarInt(sv.recruits);
        }
        buf.writeUtf(m.warStage);
        buf.writeVarInt(m.warCooldownSeconds);
        buf.writeVarInt(m.warCooldownTotal);
        buf.writeBoolean(m.defendPrompt);
        buf.writeUtf(m.defendVillage);
        buf.writeUtf(m.currencyId);
    }

    public static OpenVillageScreenMessage decode(FriendlyByteBuf buf) {
        String factionName = buf.readUtf();
        int openedIndex = buf.readVarInt();
        boolean refresh = buf.readBoolean();
        int count = buf.readVarInt();
        ArrayList<VillageInfo> villages = new ArrayList<VillageInfo>(count);
        for (int i = 0; i < count; ++i) {
            UUID id = buf.readUUID();
            String name = buf.readUtf();
            boolean capital = buf.readBoolean();
            int civilians = buf.readVarInt();
            int jobless = buf.readVarInt();
            int recruits = buf.readVarInt();
            int capacity = buf.readVarInt();
            int emeralds = buf.readVarInt();
            int leather = buf.readVarInt();
            int[] taxRates = new int[6];
            for (int j = 0; j < 6; ++j) {
                taxRates[j] = buf.readVarInt();
            }
            int taxProgress = buf.readVarInt();
            int taxInterval = buf.readVarInt();
            int taxEta = buf.readInt();
            int workerCount = buf.readVarInt();
            ArrayList<WorkerInfo> workers = new ArrayList<WorkerInfo>(workerCount);
            for (int j = 0; j < workerCount; ++j) {
                workers.add(new WorkerInfo(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readInt()));
            }
            int materialCount = buf.readVarInt();
            ArrayList<MaterialInfo> materials = new ArrayList<MaterialInfo>(materialCount);
            for (int j = 0; j < materialCount; ++j) {
                materials.add(new MaterialInfo(buf.readUtf(), buf.readVarInt()));
            }
            int stockCount = buf.readVarInt();
            ArrayList<MaterialInfo> stock = new ArrayList<MaterialInfo>(stockCount);
            for (int j = 0; j < stockCount; ++j) {
                stock.add(new MaterialInfo(buf.readUtf(), buf.readVarInt()));
            }
            int maxTreasury = buf.readVarInt();
            int workBonus = buf.readVarInt();
            int rosterCount = buf.readVarInt();
            ArrayList<RecruitInfo> roster = new ArrayList<RecruitInfo>(rosterCount);
            for (int j = 0; j < rosterCount; ++j) {
                String typeId = buf.readUtf();
                int level = buf.readVarInt();
                int armourCount = buf.readVarInt();
                String[] armour = new String[armourCount];
                for (int k = 0; k < armourCount; ++k) {
                    armour[k] = buf.readUtf();
                }
                roster.add(new RecruitInfo(typeId, level, armour, buf.readUtf(), buf.readBoolean(), buf.readVarInt(), buf.readInt(), buf.readUtf()));
            }
            String buildType = buf.readUtf();
            int buildProgress = buf.readVarInt();
            int buildThreshold = buf.readVarInt();
            int buildCost = buf.readVarInt();
            int buildChunkCost = buf.readVarInt();
            int buildEta = buf.readInt();
            boolean buildBlocked = buf.readBoolean();
            int buildShortfall = buf.readVarInt();
            boolean buildNoSpace = buf.readBoolean();
            int houseLimit = buf.readInt();
            int builtCount = buf.readVarInt();
            ArrayList<String> builtTypes = new ArrayList<String>(builtCount);
            for (int j = 0; j < builtCount; ++j) {
                builtTypes.add(buf.readUtf());
            }
            int harvestProgress = buf.readVarInt();
            int harvestInterval = buf.readVarInt();
            int harvestEta = buf.readInt();
            SmithInfo smith = new SmithInfo(buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
            int popProgress = buf.readVarInt();
            int popInterval = buf.readVarInt();
            int popEta = buf.readInt();
            boolean playerFaction = buf.readBoolean();
            villages.add(new VillageInfo(id, name, capital, civilians, jobless, recruits, capacity, emeralds, leather, workers, materials, stock, maxTreasury, workBonus, roster, taxRates, taxProgress, taxInterval, taxEta, buildType, buildProgress, buildThreshold, buildCost, buildChunkCost, buildEta, buildBlocked, buildShortfall, buildNoSpace, houseLimit, builtTypes, harvestProgress, harvestInterval, harvestEta, popProgress, popInterval, popEta, playerFaction, smith));
        }
        boolean member = buf.readBoolean();
        int battleCount = buf.readVarInt();
        ArrayList<BattleInfo> battleLog = new ArrayList<BattleInfo>(battleCount);
        for (int i = 0; i < battleCount; ++i) {
            String opponent = buf.readUtf();
            boolean attacked = buf.readBoolean();
            boolean won = buf.readBoolean();
            String attackerFaction = buf.readUtf();
            String defenderFaction = buf.readUtf();
            int attackerLost = buf.readVarInt();
            int defenderLost = buf.readVarInt();
            int atkN = buf.readVarInt();
            ArrayList<BattleInfo.Side> atkVillages = new ArrayList<BattleInfo.Side>(atkN);
            for (int j = 0; j < atkN; ++j) {
                atkVillages.add(new BattleInfo.Side(buf.readUtf(), buf.readVarInt()));
            }
            int defN = buf.readVarInt();
            ArrayList<BattleInfo.Side> defVillages = new ArrayList<BattleInfo.Side>(defN);
            for (int j = 0; j < defN; ++j) {
                defVillages.add(new BattleInfo.Side(buf.readUtf(), buf.readVarInt()));
            }
            battleLog.add(new BattleInfo(opponent, attacked, won, attackerFaction, defenderFaction, attackerLost, defenderLost, atkVillages, defVillages));
        }
        int allyScore = buf.readInt();
        int enemyScore = buf.readInt();
        int relationCount = buf.readVarInt();
        ArrayList<RelationInfo> relations = new ArrayList<RelationInfo>(relationCount);
        for (int i = 0; i < relationCount; ++i) {
            String rname = buf.readUtf();
            CompoundTag banner = buf.readNbt();
            int status = buf.readVarInt();
            int score = buf.readInt();
            int theirScore = buf.readInt();
            int modCount = buf.readVarInt();
            ArrayList<ModifierInfo> mods = new ArrayList<ModifierInfo>(modCount);
            for (int j = 0; j < modCount; ++j) {
                mods.add(new ModifierInfo(buf.readUtf(), buf.readInt()));
            }
            relations.add(new RelationInfo(rname, banner, status, score, theirScore, mods));
        }
        int targetCount = buf.readVarInt();
        ArrayList<WarTargetInfo> warTargets = new ArrayList<WarTargetInfo>(targetCount);
        for (int i = 0; i < targetCount; ++i) {
            warTargets.add(new WarTargetInfo(buf.readUUID(), buf.readUtf(), buf.readUtf()));
        }
        int hireCount = buf.readVarInt();
        ArrayList<HireOptionInfo> hireOptions = new ArrayList<HireOptionInfo>(hireCount);
        for (int i = 0; i < hireCount; ++i) {
            hireOptions.add(new HireOptionInfo(buf.readUtf(), buf.readUtf(), buf.readVarInt()));
        }
        int groupCount = buf.readVarInt();
        ArrayList<String> groups = new ArrayList<String>(groupCount);
        for (int i = 0; i < groupCount; ++i) {
            groups.add(buf.readUtf());
        }
        int commitCount = buf.readVarInt();
        ArrayList<CommitGroupInfo> commitGroups = new ArrayList<CommitGroupInfo>(commitCount);
        for (int i = 0; i < commitCount; ++i) {
            commitGroups.add(new CommitGroupInfo(buf.readUtf(), buf.readVarInt()));
        }
        int supportCount = buf.readVarInt();
        ArrayList<SupportVillageInfo> supportVillages = new ArrayList<SupportVillageInfo>(supportCount);
        for (int i = 0; i < supportCount; ++i) {
            supportVillages.add(new SupportVillageInfo(buf.readUUID(), buf.readUtf(), buf.readVarInt()));
        }
        String warStage = buf.readUtf();
        int warCooldownSeconds = buf.readVarInt();
        int warCooldownTotal = buf.readVarInt();
        boolean defendPrompt = buf.readBoolean();
        String defendVillage = buf.readUtf();
        String currencyId = buf.readUtf();
        return new OpenVillageScreenMessage(factionName, openedIndex, refresh, villages, member, battleLog, relations, allyScore, enemyScore, warTargets, hireOptions, groups, commitGroups, supportVillages, warStage, warCooldownSeconds, warCooldownTotal, defendPrompt, defendVillage, currencyId);
    }

    public static void handle(OpenVillageScreenMessage m, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                if (m.refresh) {
                    ClientHooks.updateVillageScreen(m);
                } else {
                    ClientHooks.openVillageScreen(m);
                }
            }
        });

    }

    public static final class VillageInfo {
        public final UUID id;
        public final String name;
        public final boolean capital;
        public final int civilians;
        public final int jobless;
        public final int recruits;
        public final int capacity;
        public final int emeralds;
        public final int leather;
        public final List<WorkerInfo> workers;
        public final List<MaterialInfo> materials;
        public final List<MaterialInfo> stock;
        public final int maxTreasury;
        public final int workBonus;
        public final SmithInfo smith;
        public final List<RecruitInfo> roster;
        public final int[] taxRates;
        public final int taxProgress;
        public final int taxInterval;
        public final int taxEtaSeconds;
        public final String buildType;
        public final int buildProgress;
        public final int buildThreshold;
        public final int buildCost;
        public final int buildChunkCost;
        public final int buildEtaSeconds;
        public final boolean buildBlocked;
        public final int buildShortfall;
        public final boolean buildNoSpace;
        public final int houseLimit;
        public final List<String> builtTypes;
        public final int harvestProgress;
        public final int harvestInterval;
        public final int harvestEtaSeconds;
        public final int popProgress;
        public final int popInterval;
        public final int popEtaSeconds;
        public final boolean playerFaction;

        public VillageInfo(UUID id, String name, boolean capital, int civilians, int jobless, int recruits, int capacity, int emeralds, int leather, List<WorkerInfo> workers, List<MaterialInfo> materials, List<MaterialInfo> stock, int maxTreasury, int workBonus, List<RecruitInfo> roster, int[] taxRates, int taxProgress, int taxInterval, int taxEtaSeconds, String buildType, int buildProgress, int buildThreshold, int buildCost, int buildChunkCost, int buildEtaSeconds, boolean buildBlocked, int buildShortfall, boolean buildNoSpace, int houseLimit, List<String> builtTypes, int harvestProgress, int harvestInterval, int harvestEtaSeconds, int popProgress, int popInterval, int popEtaSeconds, boolean playerFaction, SmithInfo smith) {
            this.id = id;
            this.name = name;
            this.capital = capital;
            this.civilians = civilians;
            this.jobless = jobless;
            this.recruits = recruits;
            this.capacity = capacity;
            this.emeralds = emeralds;
            this.leather = leather;
            this.workers = workers;
            this.materials = materials;
            this.stock = stock;
            this.maxTreasury = maxTreasury;
            this.workBonus = workBonus;
            this.roster = roster;
            this.taxRates = taxRates;
            this.taxProgress = taxProgress;
            this.taxInterval = taxInterval;
            this.taxEtaSeconds = taxEtaSeconds;
            this.buildType = buildType;
            this.buildProgress = buildProgress;
            this.buildThreshold = buildThreshold;
            this.buildCost = buildCost;
            this.buildChunkCost = buildChunkCost;
            this.buildEtaSeconds = buildEtaSeconds;
            this.buildBlocked = buildBlocked;
            this.buildShortfall = buildShortfall;
            this.buildNoSpace = buildNoSpace;
            this.houseLimit = houseLimit;
            this.builtTypes = builtTypes;
            this.harvestProgress = harvestProgress;
            this.harvestInterval = harvestInterval;
            this.harvestEtaSeconds = harvestEtaSeconds;
            this.popProgress = popProgress;
            this.popInterval = popInterval;
            this.popEtaSeconds = popEtaSeconds;
            this.playerFaction = playerFaction;
            this.smith = smith;
        }

        public int[] villagersByTier() {
            int[] counts = new int[6];
            counts[0] = this.jobless;
            for (WorkerInfo w : this.workers) {
                if (w.level < 1 || w.level > 5) continue;
                int n = w.level;
                counts[n] = counts[n] + 1;
            }
            return counts;
        }

        public int taxTotal() {
            int[] counts = this.villagersByTier();
            int total = 0;
            for (int t = 0; t <= 5; ++t) {
                total += counts[t] * this.taxRates[t];
            }
            return total;
        }

        public int population() {
            return this.civilians + this.recruits;
        }

        public int employed() {
            return Math.max(0, this.civilians - this.jobless);
        }
    }

    public static final class WorkerInfo {
        public final String job;
        public final String itemId;
        public final int count;
        public final int level;
        public final int xp;
        public final int xpFloor;
        public final int xpForNext;

        public WorkerInfo(String job, String itemId, int count, int level, int xp, int xpFloor, int xpForNext) {
            this.job = job;
            this.itemId = itemId;
            this.count = count;
            this.level = level;
            this.xp = xp;
            this.xpFloor = xpFloor;
            this.xpForNext = xpForNext;
        }
    }

    public static final class MaterialInfo {
        public final String itemId;
        public final int count;

        public MaterialInfo(String itemId, int count) {
            this.itemId = itemId;
            this.count = count;
        }
    }

    public static final class RecruitInfo {
        public final String typeId;
        public final int level;
        public final String[] armourIds;
        public final String weaponId;
        public final boolean leader;
        public final int role;
        public final int party;
        public final String title;

        public RecruitInfo(String typeId, int level, String[] armourIds, String weaponId, boolean leader, int role, int party, String title) {
            this.typeId = typeId;
            this.level = level;
            this.armourIds = armourIds;
            this.weaponId = weaponId;
            this.leader = leader;
            this.role = role;
            this.party = party;
            this.title = title;
        }
    }

    public static final class SmithInfo {
        public final boolean present;
        public final boolean active;
        public final int ticks;
        public final int total;
        public final int stepTicks;
        public final int piece;
        public final int leather;
        public final int leatherPerSet;
        public final boolean allArmoured;

        public SmithInfo(boolean present, boolean active, int ticks, int total, int stepTicks, int piece, int leather, int leatherPerSet, boolean allArmoured) {
            this.present = present;
            this.active = active;
            this.ticks = ticks;
            this.total = total;
            this.stepTicks = stepTicks;
            this.piece = piece;
            this.leather = leather;
            this.leatherPerSet = leatherPerSet;
            this.allArmoured = allArmoured;
        }

        public static SmithInfo none() {
            return new SmithInfo(false, false, 0, 0, 1, 0, 0, 0, false);
        }
    }

    public static final class BattleInfo {
        public final String opponent;
        public final boolean attacked;
        public final boolean won;
        public final String attackerFaction;
        public final String defenderFaction;
        public final int attackerLost;
        public final int defenderLost;
        public final List<Side> attackerVillages;
        public final List<Side> defenderVillages;

        public BattleInfo(String opponent, boolean attacked, boolean won, String attackerFaction, String defenderFaction, int attackerLost, int defenderLost, List<Side> attackerVillages, List<Side> defenderVillages) {
            this.opponent = opponent;
            this.attacked = attacked;
            this.won = won;
            this.attackerFaction = attackerFaction;
            this.defenderFaction = defenderFaction;
            this.attackerLost = attackerLost;
            this.defenderLost = defenderLost;
            this.attackerVillages = attackerVillages;
            this.defenderVillages = defenderVillages;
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

    public static final class RelationInfo {
        public final String name;
        public final CompoundTag banner;
        public final int status;
        public final int score;
        public final int theirScore;
        public final List<ModifierInfo> modifiers;

        public RelationInfo(String name, CompoundTag banner, int status, int score, int theirScore, List<ModifierInfo> modifiers) {
            this.name = name;
            this.banner = banner;
            this.status = status;
            this.score = score;
            this.theirScore = theirScore;
            this.modifiers = modifiers;
        }
    }

    public static final class ModifierInfo {
        public final String label;
        public final int value;

        public ModifierInfo(String label, int value) {
            this.label = label;
            this.value = value;
        }
    }

    public static final class WarTargetInfo {
        public final UUID villageId;
        public final String villageName;
        public final String factionName;

        public WarTargetInfo(UUID villageId, String villageName, String factionName) {
            this.villageId = villageId;
            this.villageName = villageName;
            this.factionName = factionName;
        }
    }

    public static final class HireOptionInfo {
        public final String type;
        public final String displayName;
        public final int cost;

        public HireOptionInfo(String type, String displayName, int cost) {
            this.type = type;
            this.displayName = displayName;
            this.cost = cost;
        }
    }

    public static final class CommitGroupInfo {
        public final String name;
        public final int count;

        public CommitGroupInfo(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    public static final class SupportVillageInfo {
        public final UUID id;
        public final String name;
        public final int recruits;

        public SupportVillageInfo(UUID id, String name, int recruits) {
            this.id = id;
            this.name = name;
            this.recruits = recruits;
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

