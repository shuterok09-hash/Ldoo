/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.client.ClientHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

public final class OpenVillageScreenMessage {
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
        buf.m_130070_(m.factionName);
        buf.m_130130_(m.openedIndex);
        buf.writeBoolean(m.refresh);
        buf.m_130130_(m.villages.size());
        for (VillageInfo v : m.villages) {
            buf.m_130077_(v.id);
            buf.m_130070_(v.name);
            buf.writeBoolean(v.capital);
            buf.m_130130_(v.civilians);
            buf.m_130130_(v.jobless);
            buf.m_130130_(v.recruits);
            buf.m_130130_(v.capacity);
            buf.m_130130_(v.emeralds);
            buf.m_130130_(v.leather);
            for (int rate : v.taxRates) {
                buf.m_130130_(rate);
            }
            buf.m_130130_(v.taxProgress);
            buf.m_130130_(v.taxInterval);
            buf.writeInt(v.taxEtaSeconds);
            buf.m_130130_(v.workers.size());
            for (WorkerInfo w : v.workers) {
                buf.m_130070_(w.job);
                buf.m_130070_(w.itemId);
                buf.m_130130_(w.count);
                buf.m_130130_(w.level);
                buf.m_130130_(w.xp);
                buf.m_130130_(w.xpFloor);
                buf.writeInt(w.xpForNext);
            }
            buf.m_130130_(v.materials.size());
            for (MaterialInfo m2 : v.materials) {
                buf.m_130070_(m2.itemId);
                buf.m_130130_(m2.count);
            }
            buf.m_130130_(v.stock.size());
            for (MaterialInfo m2 : v.stock) {
                buf.m_130070_(m2.itemId);
                buf.m_130130_(m2.count);
            }
            buf.m_130130_(v.maxTreasury);
            buf.m_130130_(v.workBonus);
            buf.m_130130_(v.roster.size());
            for (RecruitInfo r : v.roster) {
                buf.m_130070_(r.typeId);
                buf.m_130130_(r.level);
                buf.m_130130_(r.armourIds.length);
                for (String id : r.armourIds) {
                    buf.m_130070_(id);
                }
                buf.m_130070_(r.weaponId);
                buf.writeBoolean(r.leader);
                buf.m_130130_(r.role);
                buf.writeInt(r.party);
                buf.m_130070_(r.title);
            }
            buf.m_130070_(v.buildType);
            buf.m_130130_(v.buildProgress);
            buf.m_130130_(v.buildThreshold);
            buf.m_130130_(v.buildCost);
            buf.m_130130_(v.buildChunkCost);
            buf.writeInt(v.buildEtaSeconds);
            buf.writeBoolean(v.buildBlocked);
            buf.m_130130_(v.buildShortfall);
            buf.writeBoolean(v.buildNoSpace);
            buf.writeInt(v.houseLimit);
            buf.m_130130_(v.builtTypes.size());
            for (String t : v.builtTypes) {
                buf.m_130070_(t);
            }
            buf.m_130130_(v.harvestProgress);
            buf.m_130130_(v.harvestInterval);
            buf.writeInt(v.harvestEtaSeconds);
            buf.writeBoolean(v.smith.present);
            buf.writeBoolean(v.smith.active);
            buf.m_130130_(v.smith.ticks);
            buf.m_130130_(v.smith.total);
            buf.m_130130_(v.smith.stepTicks);
            buf.m_130130_(v.smith.piece);
            buf.m_130130_(v.smith.leather);
            buf.m_130130_(v.smith.leatherPerSet);
            buf.writeBoolean(v.smith.allArmoured);
            buf.m_130130_(v.popProgress);
            buf.m_130130_(v.popInterval);
            buf.writeInt(v.popEtaSeconds);
            buf.writeBoolean(v.playerFaction);
        }
        buf.writeBoolean(m.member);
        buf.m_130130_(m.battleLog.size());
        for (BattleInfo bi : m.battleLog) {
            buf.m_130070_(bi.opponent);
            buf.writeBoolean(bi.attacked);
            buf.writeBoolean(bi.won);
            buf.m_130070_(bi.attackerFaction);
            buf.m_130070_(bi.defenderFaction);
            buf.m_130130_(bi.attackerLost);
            buf.m_130130_(bi.defenderLost);
            buf.m_130130_(bi.attackerVillages.size());
            Object object = bi.attackerVillages.iterator();
            while (object.hasNext()) {
                BattleInfo.Side s = (BattleInfo.Side)object.next();
                buf.m_130070_(s.name);
                buf.m_130130_(s.committed);
            }
            buf.m_130130_(bi.defenderVillages.size());
            for (BattleInfo.Side s : bi.defenderVillages) {
                buf.m_130070_(s.name);
                buf.m_130130_(s.committed);
            }
        }
        buf.writeInt(m.allyScore);
        buf.writeInt(m.enemyScore);
        buf.m_130130_(m.relations.size());
        for (RelationInfo ri : m.relations) {
            buf.m_130070_(ri.name);
            buf.m_130079_(ri.banner);
            buf.m_130130_(ri.status);
            buf.writeInt(ri.score);
            buf.writeInt(ri.theirScore);
            buf.m_130130_(ri.modifiers.size());
            for (ModifierInfo mi : ri.modifiers) {
                buf.m_130070_(mi.label);
                buf.writeInt(mi.value);
            }
        }
        buf.m_130130_(m.warTargets.size());
        for (WarTargetInfo wt : m.warTargets) {
            buf.m_130077_(wt.villageId);
            buf.m_130070_(wt.villageName);
            buf.m_130070_(wt.factionName);
        }
        buf.m_130130_(m.hireOptions.size());
        for (HireOptionInfo ho : m.hireOptions) {
            buf.m_130070_(ho.type);
            buf.m_130070_(ho.displayName);
            buf.m_130130_(ho.cost);
        }
        buf.m_130130_(m.groups.size());
        for (String g : m.groups) {
            buf.m_130070_(g);
        }
        buf.m_130130_(m.commitGroups.size());
        for (CommitGroupInfo cg : m.commitGroups) {
            buf.m_130070_(cg.name);
            buf.m_130130_(cg.count);
        }
        buf.m_130130_(m.supportVillages.size());
        for (SupportVillageInfo sv : m.supportVillages) {
            buf.m_130077_(sv.id);
            buf.m_130070_(sv.name);
            buf.m_130130_(sv.recruits);
        }
        buf.m_130070_(m.warStage);
        buf.m_130130_(m.warCooldownSeconds);
        buf.m_130130_(m.warCooldownTotal);
        buf.writeBoolean(m.defendPrompt);
        buf.m_130070_(m.defendVillage);
        buf.m_130070_(m.currencyId);
    }

    public static OpenVillageScreenMessage decode(FriendlyByteBuf buf) {
        String factionName = buf.m_130277_();
        int openedIndex = buf.m_130242_();
        boolean refresh = buf.readBoolean();
        int count = buf.m_130242_();
        ArrayList<VillageInfo> villages = new ArrayList<VillageInfo>(count);
        for (int i = 0; i < count; ++i) {
            UUID id = buf.m_130259_();
            String name = buf.m_130277_();
            boolean capital = buf.readBoolean();
            int civilians = buf.m_130242_();
            int jobless = buf.m_130242_();
            int recruits = buf.m_130242_();
            int capacity = buf.m_130242_();
            int emeralds = buf.m_130242_();
            int leather = buf.m_130242_();
            int[] taxRates = new int[6];
            for (int j = 0; j < 6; ++j) {
                taxRates[j] = buf.m_130242_();
            }
            int taxProgress = buf.m_130242_();
            int taxInterval = buf.m_130242_();
            int taxEta = buf.readInt();
            int workerCount = buf.m_130242_();
            ArrayList<WorkerInfo> workers = new ArrayList<WorkerInfo>(workerCount);
            for (int j = 0; j < workerCount; ++j) {
                workers.add(new WorkerInfo(buf.m_130277_(), buf.m_130277_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.readInt()));
            }
            int materialCount = buf.m_130242_();
            ArrayList<MaterialInfo> materials = new ArrayList<MaterialInfo>(materialCount);
            for (int j = 0; j < materialCount; ++j) {
                materials.add(new MaterialInfo(buf.m_130277_(), buf.m_130242_()));
            }
            int stockCount = buf.m_130242_();
            ArrayList<MaterialInfo> stock = new ArrayList<MaterialInfo>(stockCount);
            for (int j = 0; j < stockCount; ++j) {
                stock.add(new MaterialInfo(buf.m_130277_(), buf.m_130242_()));
            }
            int maxTreasury = buf.m_130242_();
            int workBonus = buf.m_130242_();
            int rosterCount = buf.m_130242_();
            ArrayList<RecruitInfo> roster = new ArrayList<RecruitInfo>(rosterCount);
            for (int j = 0; j < rosterCount; ++j) {
                String typeId = buf.m_130277_();
                int level = buf.m_130242_();
                int armourCount = buf.m_130242_();
                String[] armour = new String[armourCount];
                for (int k = 0; k < armourCount; ++k) {
                    armour[k] = buf.m_130277_();
                }
                roster.add(new RecruitInfo(typeId, level, armour, buf.m_130277_(), buf.readBoolean(), buf.m_130242_(), buf.readInt(), buf.m_130277_()));
            }
            String buildType = buf.m_130277_();
            int buildProgress = buf.m_130242_();
            int buildThreshold = buf.m_130242_();
            int buildCost = buf.m_130242_();
            int buildChunkCost = buf.m_130242_();
            int buildEta = buf.readInt();
            boolean buildBlocked = buf.readBoolean();
            int buildShortfall = buf.m_130242_();
            boolean buildNoSpace = buf.readBoolean();
            int houseLimit = buf.readInt();
            int builtCount = buf.m_130242_();
            ArrayList<String> builtTypes = new ArrayList<String>(builtCount);
            for (int j = 0; j < builtCount; ++j) {
                builtTypes.add(buf.m_130277_());
            }
            int harvestProgress = buf.m_130242_();
            int harvestInterval = buf.m_130242_();
            int harvestEta = buf.readInt();
            SmithInfo smith = new SmithInfo(buf.readBoolean(), buf.readBoolean(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.m_130242_(), buf.readBoolean());
            int popProgress = buf.m_130242_();
            int popInterval = buf.m_130242_();
            int popEta = buf.readInt();
            boolean playerFaction = buf.readBoolean();
            villages.add(new VillageInfo(id, name, capital, civilians, jobless, recruits, capacity, emeralds, leather, workers, materials, stock, maxTreasury, workBonus, roster, taxRates, taxProgress, taxInterval, taxEta, buildType, buildProgress, buildThreshold, buildCost, buildChunkCost, buildEta, buildBlocked, buildShortfall, buildNoSpace, houseLimit, builtTypes, harvestProgress, harvestInterval, harvestEta, popProgress, popInterval, popEta, playerFaction, smith));
        }
        boolean member = buf.readBoolean();
        int battleCount = buf.m_130242_();
        ArrayList<BattleInfo> battleLog = new ArrayList<BattleInfo>(battleCount);
        for (int i = 0; i < battleCount; ++i) {
            String opponent = buf.m_130277_();
            boolean attacked = buf.readBoolean();
            boolean won = buf.readBoolean();
            String attackerFaction = buf.m_130277_();
            String defenderFaction = buf.m_130277_();
            int attackerLost = buf.m_130242_();
            int defenderLost = buf.m_130242_();
            int atkN = buf.m_130242_();
            ArrayList<BattleInfo.Side> atkVillages = new ArrayList<BattleInfo.Side>(atkN);
            for (int j = 0; j < atkN; ++j) {
                atkVillages.add(new BattleInfo.Side(buf.m_130277_(), buf.m_130242_()));
            }
            int defN = buf.m_130242_();
            ArrayList<BattleInfo.Side> defVillages = new ArrayList<BattleInfo.Side>(defN);
            for (int j = 0; j < defN; ++j) {
                defVillages.add(new BattleInfo.Side(buf.m_130277_(), buf.m_130242_()));
            }
            battleLog.add(new BattleInfo(opponent, attacked, won, attackerFaction, defenderFaction, attackerLost, defenderLost, atkVillages, defVillages));
        }
        int allyScore = buf.readInt();
        int enemyScore = buf.readInt();
        int relationCount = buf.m_130242_();
        ArrayList<RelationInfo> relations = new ArrayList<RelationInfo>(relationCount);
        for (int i = 0; i < relationCount; ++i) {
            String rname = buf.m_130277_();
            CompoundTag banner = buf.m_130260_();
            int status = buf.m_130242_();
            int score = buf.readInt();
            int theirScore = buf.readInt();
            int modCount = buf.m_130242_();
            ArrayList<ModifierInfo> mods = new ArrayList<ModifierInfo>(modCount);
            for (int j = 0; j < modCount; ++j) {
                mods.add(new ModifierInfo(buf.m_130277_(), buf.readInt()));
            }
            relations.add(new RelationInfo(rname, banner, status, score, theirScore, mods));
        }
        int targetCount = buf.m_130242_();
        ArrayList<WarTargetInfo> warTargets = new ArrayList<WarTargetInfo>(targetCount);
        for (int i = 0; i < targetCount; ++i) {
            warTargets.add(new WarTargetInfo(buf.m_130259_(), buf.m_130277_(), buf.m_130277_()));
        }
        int hireCount = buf.m_130242_();
        ArrayList<HireOptionInfo> hireOptions = new ArrayList<HireOptionInfo>(hireCount);
        for (int i = 0; i < hireCount; ++i) {
            hireOptions.add(new HireOptionInfo(buf.m_130277_(), buf.m_130277_(), buf.m_130242_()));
        }
        int groupCount = buf.m_130242_();
        ArrayList<String> groups = new ArrayList<String>(groupCount);
        for (int i = 0; i < groupCount; ++i) {
            groups.add(buf.m_130277_());
        }
        int commitCount = buf.m_130242_();
        ArrayList<CommitGroupInfo> commitGroups = new ArrayList<CommitGroupInfo>(commitCount);
        for (int i = 0; i < commitCount; ++i) {
            commitGroups.add(new CommitGroupInfo(buf.m_130277_(), buf.m_130242_()));
        }
        int supportCount = buf.m_130242_();
        ArrayList<SupportVillageInfo> supportVillages = new ArrayList<SupportVillageInfo>(supportCount);
        for (int i = 0; i < supportCount; ++i) {
            supportVillages.add(new SupportVillageInfo(buf.m_130259_(), buf.m_130277_(), buf.m_130242_()));
        }
        String warStage = buf.m_130277_();
        int warCooldownSeconds = buf.m_130242_();
        int warCooldownTotal = buf.m_130242_();
        boolean defendPrompt = buf.readBoolean();
        String defendVillage = buf.m_130277_();
        String currencyId = buf.m_130277_();
        return new OpenVillageScreenMessage(factionName, openedIndex, refresh, villages, member, battleLog, relations, allyScore, enemyScore, warTargets, hireOptions, groups, commitGroups, supportVillages, warStage, warCooldownSeconds, warCooldownTotal, defendPrompt, defendVillage, currencyId);
    }

    public static void handle(OpenVillageScreenMessage m, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                if (m.refresh) {
                    ClientHooks.updateVillageScreen(m);
                } else {
                    ClientHooks.openVillageScreen(m);
                }
            }
        });
        ctx.setPacketHandled(true);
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
}

