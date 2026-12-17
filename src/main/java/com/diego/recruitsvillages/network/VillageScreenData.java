/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;


import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.GearTiers;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.RecruitGear;
import com.diego.recruitsvillages.materialize.Smith;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.player.PlayerFactionService;
import com.diego.recruitsvillages.sim.Currency;
import com.diego.recruitsvillages.sim.Economy;
import com.diego.recruitsvillages.sim.FoodJobs;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.MineProduction;
import com.diego.recruitsvillages.sim.Population;
import com.diego.recruitsvillages.sim.Relations;
import com.diego.recruitsvillages.sim.Taxes;
import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.world.RecruitsDiplomacyManager;
import com.talhanation.recruits.world.RecruitsGroup;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class VillageScreenData {
    public static OpenVillageScreenMessage build(ServerLevel level, LivingVillagesSavedData data, FactionData faction, boolean refresh, @Nullable ServerPlayer viewer) {
        FactionData capital = data.getCapital(faction);
        List<FactionData> villages = data.getFactionVillages(faction);
        villages.sort((a, b) -> Boolean.compare(b.isCapital(), a.isCapital()));
        ArrayList<OpenVillageScreenMessage.VillageInfo> infos = new ArrayList<OpenVillageScreenMessage.VillageInfo>();
        int openedIndex = 0;
        for (int i = 0; i < villages.size(); ++i) {
            FactionData v = villages.get(i);
            if (v.getId().equals(faction.getId())) {
                openedIndex = i;
            }
            infos.add(VillageScreenData.infoOf(level, v, viewer));
        }
        boolean member = VillageScreenData.isMember(level, viewer, faction);
        List<OpenVillageScreenMessage.BattleInfo> battleLog = member ? VillageScreenData.battleLogFor(data, capital) : List.of();
        List<OpenVillageScreenMessage.RelationInfo> relations = member ? VillageScreenData.relationsFor(level, data, capital) : List.of();
        List<OpenVillageScreenMessage.WarTargetInfo> warTargets = member ? VillageScreenData.warTargetsFor(data, faction) : List.of();
        List<OpenVillageScreenMessage.HireOptionInfo> hireOptions = member ? VillageScreenData.hireOptions() : List.of();
        List<String> groups = member && viewer != null ? PlayerFactionService.groupNames(viewer) : List.of();
        List<OpenVillageScreenMessage.CommitGroupInfo> commitGroups = member && viewer != null ? VillageScreenData.commitGroupsFor(viewer) : List.of();
        List<OpenVillageScreenMessage.SupportVillageInfo> supportVillages = member ? VillageScreenData.supportVillagesFor(data, faction) : List.of();
        String warStage = capital.isPlayerFaction() ? "" : capital.getWarStage().name();
        int warCooldown = member ? WarManager.declareCooldownRemaining(level, capital) : 0;
        int warCooldownTotal = (Integer)RecruitsVillagesConfig.WAR_DECLARE_COOLDOWN_SECONDS.get();
        return new OpenVillageScreenMessage(capital.getName(), openedIndex, refresh, infos, member, battleLog, relations, (Integer)RecruitsVillagesConfig.REL_ALLY_SCORE.get(), (Integer)RecruitsVillagesConfig.REL_ENEMY_SCORE.get(), warTargets, hireOptions, groups, commitGroups, supportVillages, warStage, warCooldown, warCooldownTotal, false, "", Currency.id());
    }

    private static boolean isMember(ServerLevel level, @Nullable ServerPlayer viewer, FactionData faction) {
        if (viewer == null) {
            return false;
        }
        FactionData own = PlayerFactionService.factionOfPlayer(level, viewer);
        return own != null && own.getFactionId().equals(faction.getFactionId());
    }

    static List<OpenVillageScreenMessage.RelationInfo> relationsFor(ServerLevel level, LivingVillagesSavedData data, FactionData capital) {
        ArrayList<OpenVillageScreenMessage.RelationInfo> out = new ArrayList<OpenVillageScreenMessage.RelationInfo>();
        for (FactionData other : data.getFactions()) {
            if (!other.isCapital() || other.getId().equals(capital.getId())) continue;
            ArrayList<OpenVillageScreenMessage.ModifierInfo> mods = new ArrayList<OpenVillageScreenMessage.ModifierInfo>();
            int score = 0;
            for (Relations.Modifier m : Relations.modifiers(level, capital, other)) {
                mods.add(new OpenVillageScreenMessage.ModifierInfo(m.label(), m.value()));
                score += m.value();
            }
            out.add(new OpenVillageScreenMessage.RelationInfo(other.getName(), other.getBannerData(), Relations.status(capital, other), score, Relations.score(level, other, capital), mods));
        }
        out.sort((a, c) -> {
            int rank = VillageScreenData.rank(c.status) - VillageScreenData.rank(a.status);
            return rank != 0 ? rank : Integer.compare(a.score, c.score);
        });
        return out;
    }

    private static int rank(int status) {
        return status == 2 ? 2 : (status == 1 ? 1 : 0);
    }

    private static List<OpenVillageScreenMessage.BattleInfo> battleLogFor(LivingVillagesSavedData data, FactionData capital) {
        UUID us = capital.getFactionId();
        ArrayList<OpenVillageScreenMessage.BattleInfo> out = new ArrayList<OpenVillageScreenMessage.BattleInfo>();
        for (LivingVillagesSavedData.BattleRecord r : data.battlesFor(us)) {
            boolean attacked = r.attackerFactionId.equals(us);
            String opponent = attacked ? r.defenderName : r.attackerName;
            boolean won = attacked == r.attackerWon;
            out.add(new OpenVillageScreenMessage.BattleInfo(opponent, attacked, won, r.attackerName, r.defenderName, r.attackerLost, r.defenderLost, VillageScreenData.sides(r.attackerVillages), VillageScreenData.sides(r.defenderVillages)));
        }
        return out;
    }

    private static List<OpenVillageScreenMessage.BattleInfo.Side> sides(List<LivingVillagesSavedData.BattleRecord.Side> in) {
        ArrayList<OpenVillageScreenMessage.BattleInfo.Side> out = new ArrayList<OpenVillageScreenMessage.BattleInfo.Side>(in.size());
        for (LivingVillagesSavedData.BattleRecord.Side s : in) {
            out.add(new OpenVillageScreenMessage.BattleInfo.Side(s.name, s.committed));
        }
        return out;
    }

    private static List<OpenVillageScreenMessage.WarTargetInfo> warTargetsFor(LivingVillagesSavedData data, FactionData faction) {
        UUID ourFactionId = faction.getFactionId();
        String ourTeam = faction.getStringID();
        ArrayList<FactionData> candidates = new ArrayList<FactionData>();
        for (FactionData v2 : data.getFactions()) {
            if (v2.getFactionId().equals(ourFactionId) || VillageScreenData.isAlly(ourTeam, v2.getStringID())) continue;
            candidates.add(v2);
        }
        candidates.sort(Comparator.comparingDouble(v -> v.getCenterPos().distSqr((Vec3i)faction.getCenterPos())));
        ArrayList<OpenVillageScreenMessage.WarTargetInfo> out = new ArrayList<OpenVillageScreenMessage.WarTargetInfo>();
        for (int i = 0; i < candidates.size() && out.size() < 5; ++i) {
            FactionData v3 = (FactionData)candidates.get(i);
            out.add(new OpenVillageScreenMessage.WarTargetInfo(v3.getId(), v3.getName(), data.getCapital(v3).getName()));
        }
        return out;
    }

    private static boolean isAlly(String teamA, String teamB) {
        if (FactionEvents.recruitsDiplomacyManager == null || teamA == null || teamB == null || teamA.isEmpty() || teamB.isEmpty()) {
            return false;
        }
        return FactionEvents.recruitsDiplomacyManager.getRelation(teamA, teamB) == RecruitsDiplomacyManager.DiplomacyStatus.ALLY;
    }

    private static List<OpenVillageScreenMessage.CommitGroupInfo> commitGroupsFor(ServerPlayer viewer) {
        ArrayList<OpenVillageScreenMessage.CommitGroupInfo> out = new ArrayList<OpenVillageScreenMessage.CommitGroupInfo>();
        if (RecruitEvents.recruitsGroupsManager == null) {
            return out;
        }
        for (RecruitsGroup g : RecruitEvents.recruitsGroupsManager.getPlayerGroups((Player)viewer)) {
            out.add(new OpenVillageScreenMessage.CommitGroupInfo(g.getName(), g.members == null ? 0 : g.members.size()));
        }
        return out;
    }

    private static List<OpenVillageScreenMessage.SupportVillageInfo> supportVillagesFor(LivingVillagesSavedData data, FactionData faction) {
        ArrayList<OpenVillageScreenMessage.SupportVillageInfo> out = new ArrayList<OpenVillageScreenMessage.SupportVillageInfo>();
        int floor = WarManager.minWarRecruits();
        for (FactionData v : data.getFactionVillages(faction)) {
            if (v.isPlayerFaction() || v.getRecruitCount() < floor) continue;
            out.add(new OpenVillageScreenMessage.SupportVillageInfo(v.getId(), v.getName(), v.getRecruitCount()));
        }
        return out;
    }

    private static List<OpenVillageScreenMessage.HireOptionInfo> hireOptions() {
        ArrayList<OpenVillageScreenMessage.HireOptionInfo> out = new ArrayList<OpenVillageScreenMessage.HireOptionInfo>();
        for (Map.Entry<String, Integer> e : Economy.recruitPrices().entrySet()) {
            String full = e.getKey();
            int colon = full.indexOf(58);
            String shortName = colon < 0 ? full : full.substring(colon + 1);
            out.add(new OpenVillageScreenMessage.HireOptionInfo(shortName, VillageScreenData.displayName(full), e.getValue()));
        }
        return out;
    }

    private static String displayName(String typeId) {
        Identifier id = Identifier.tryParse((String)typeId);
        EntityType type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null);
        return type != null ? type.getDescription().getString() : typeId;
    }

    private static OpenVillageScreenMessage.VillageInfo infoOf(ServerLevel level, FactionData v, @Nullable ServerPlayer viewer) {
        StructureSlot building = VillageScreenData.pendingBuilding(v);
        int foodInterval = (Integer)RecruitsVillagesConfig.FOOD_INTERVAL_STEPS.get();
        int taxInterval = (Integer)RecruitsVillagesConfig.TAX_INTERVAL_STEPS.get();
        int popInterval = (Integer)RecruitsVillagesConfig.VILLAGER_INTERVAL_STEPS.get();
        int[] taxRates = new int[6];
        for (int t = 0; t <= 5; ++t) {
            taxRates[t] = Taxes.rate(t);
        }
        boolean playerFaction = v.isPlayerFaction();
        List<OpenVillageScreenMessage.RecruitInfo> roster = playerFaction && viewer != null ? VillageScreenData.personalRoster(level, viewer) : VillageScreenData.rosterOf(level, v);
        int recruits = playerFaction && viewer != null ? roster.size() : v.getRecruitCount();
        return new OpenVillageScreenMessage.VillageInfo(v.getId(), v.getName(), v.isCapital(), v.getCivilianCount(), Population.jobless(v), recruits, Population.capacity(v), v.getEmeralds(), v.getLeather(), VillageScreenData.workersOf(v), VillageScreenData.materialsOf(v), VillageScreenData.stockOf(v), (Integer)RecruitsVillagesConfig.MAX_TREASURY.get(), (int)Math.round(((Double)RecruitsVillagesConfig.TAX_FREE_WORK_BONUS.get() - 1.0) * 100.0), roster, taxRates, v.getTaxStepProgress(), taxInterval, VillageScreenData.stepsToSeconds(Math.max(0, taxInterval - v.getTaxStepProgress())), building == null ? "" : (building.isUpgrading() ? "house upgrade" : building.getType()), building == null ? 0 : (building.isUpgrading() ? building.getUpgradeProgress() : building.getBuildProgress()), (Integer)RecruitsVillagesConfig.STRUCTURE_THRESHOLD.get(), building == null ? 0 : Economy.structureCost(building.isUpgrading() ? "house_upgrade" : building.getType()), building != null && building.isUpgrading() ? 0 : VillageScreenData.chunkCostOf(level, v, building), building == null ? -1 : VillageScreenData.buildEtaSeconds(v, building), building != null && VillageScreenData.buildShortfall(level, v, building) > 0, building == null ? 0 : VillageScreenData.buildShortfall(level, v, building), building != null && building.isBuilt() && !building.isPlaced() && !building.isUpgrading(), v.getHouseLimit(), VillageScreenData.builtTypesOf(v), v.getFoodStepProgress(), foodInterval, VillageScreenData.stepsToSeconds(Math.max(0, foodInterval - v.getFoodStepProgress())), v.getPopulationStepProgress(), popInterval, VillageScreenData.stepsToSeconds(Math.max(0, popInterval - v.getPopulationStepProgress())), playerFaction, VillageScreenData.smithOf(v));
    }

    private static List<OpenVillageScreenMessage.RecruitInfo> personalRoster(ServerLevel level, ServerPlayer viewer) {
        ArrayList<OpenVillageScreenMessage.RecruitInfo> out = new ArrayList<OpenVillageScreenMessage.RecruitInfo>();
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get() + 32.0;
        AABB box = new AABB(viewer.blockPosition()).inflate(r);
        EquipmentSlot[] slots = GearTiers.armourSlots();
        for (AbstractRecruitEntity e : level.getEntitiesOfClass(AbstractRecruitEntity.class, box, x -> x.getIsOwned() && x.getOwnerUUID() != null && x.getOwnerUUID().equals(viewer.getUUID()) && x.isAlive())) {
            String[] armour = new String[slots.length];
            for (int i = 0; i < slots.length; ++i) {
                armour[i] = VillageScreenData.idOf(e.getItemBySlot(slots[i]));
            }
            out.add(new OpenVillageScreenMessage.RecruitInfo(EntityType.getKey((EntityType)e.getType()).toString(), e.getXpLevel(), armour, VillageScreenData.idOf(e.getMainHandItem()), false, 0, -1, ""));
        }
        return out;
    }

    private static OpenVillageScreenMessage.SmithInfo smithOf(FactionData v) {
        StructureSlot slot = Smith.armourSmithOf(v);
        if (slot == null) {
            return OpenVillageScreenMessage.SmithInfo.none();
        }
        boolean allArmoured = !slot.isSmithActive() && Smith.everyoneEquipped(v, slot);
        return new OpenVillageScreenMessage.SmithInfo(true, slot.isSmithActive(), slot.getSmithTicks(), Smith.setTicks(slot), slot.getSmithStepTicks() > 0 ? slot.getSmithStepTicks() : Smith.stepTicks(slot), Smith.currentPiece(slot), Smith.stockFor(v, slot), Smith.orderCost(v, slot), allArmoured);
    }

    private static List<OpenVillageScreenMessage.MaterialInfo> stockOf(FactionData v) {
        ArrayList<OpenVillageScreenMessage.MaterialInfo> out = new ArrayList<OpenVillageScreenMessage.MaterialInfo>();
        for (String material : v.materialsHeld()) {
            int held = v.getMaterial(material);
            if (held <= 0) continue;
            out.add(new OpenVillageScreenMessage.MaterialInfo(material, held));
        }
        return out;
    }

    private static List<OpenVillageScreenMessage.MaterialInfo> materialsOf(FactionData v) {
        ArrayList<OpenVillageScreenMessage.MaterialInfo> out = new ArrayList<OpenVillageScreenMessage.MaterialInfo>();
        for (FoodJobs.Output o : FoodJobs.materialOutputs(v)) {
            out.add(new OpenVillageScreenMessage.MaterialInfo(String.valueOf(BuiltInRegistries.ITEM.getKey(o.item())), o.count()));
        }
        for (StructureSlot smith : new StructureSlot[]{Smith.armourSmithOf(v), Smith.weaponSmithOf(v)}) {
            if (smith == null || !smith.isSmithActive()) continue;
            out.add(new OpenVillageScreenMessage.MaterialInfo(String.valueOf(BuiltInRegistries.ITEM.getKey(Smith.pieceItem(smith))), 1));
        }
        return out;
    }

    private static List<OpenVillageScreenMessage.WorkerInfo> workersOf(FactionData v) {
        ArrayList<OpenVillageScreenMessage.WorkerInfo> workers = new ArrayList<OpenVillageScreenMessage.WorkerInfo>();
        for (StructureSlot slot : v.getStructures()) {
            int count;
            String itemId;
            if (!slot.isBuilt() || !slot.isWorkerAssigned() || !Jobs.isJobBuilding(slot.getType())) continue;
            int level = Jobs.levelOf(slot);
            if (Jobs.isSmith(slot.getType())) {
                itemId = String.valueOf(BuiltInRegistries.ITEM.getKey(Smith.pieceItem(slot)));
                count = 0;
            } else if ("mine".equals(slot.getType())) {
                itemId = MineProduction.signatureMaterial(slot);
                count = MineProduction.hauledPerLoad(slot);
            } else {
                FoodJobs.Output out = FoodJobs.output(slot.getType(), level);
                if (out == null) continue;
                itemId = String.valueOf(BuiltInRegistries.ITEM.getKey(out.item()));
                count = out.count();
            }
            workers.add(new OpenVillageScreenMessage.WorkerInfo(slot.getType(), itemId, count, level, slot.getWorkerXp(), level <= 1 ? 0 : Jobs.xpForNextLevel(slot, level - 1), Jobs.xpForNextLevel(slot, level)));
        }
        return workers;
    }

    static List<OpenVillageScreenMessage.RecruitInfo> rosterOf(ServerLevel level, FactionData v) {
        ArrayList<RecruitUnit> units = new ArrayList<RecruitUnit>(v.getRoster());
        units.sort(Comparator.comparingInt((RecruitUnit u) -> u.hasParty() ? u.getParty() : Integer.MAX_VALUE).thenComparingInt(u -> u.isPartyHead() ? 0 : 1).thenComparing(Comparator.comparingInt(RecruitUnit::getLevel).reversed()).thenComparingInt(u -> -(u.getArmourTier() + u.getWeaponTier())));
        EquipmentSlot[] slots = GearTiers.armourSlots();
        ArrayList<OpenVillageScreenMessage.RecruitInfo> roster = new ArrayList<OpenVillageScreenMessage.RecruitInfo>(units.size());
        for (RecruitUnit u2 : units) {
            String weaponId;
            String[] armour = new String[slots.length];
            AbstractRecruitEntity entity = VillageScreenData.liveEntityFor(level, v, u2);
            if (entity != null) {
                for (int i = 0; i < slots.length; ++i) {
                    armour[i] = VillageScreenData.idOf(entity.getItemBySlot(slots[i]));
                }
                weaponId = VillageScreenData.idOf(entity.getMainHandItem());
            } else {
                for (int i = 0; i < slots.length; ++i) {
                    armour[i] = VillageScreenData.idOf(GearTiers.armour(u2.getArmourTier(), slots[i]));
                }
                weaponId = VillageScreenData.idOf(RecruitGear.weaponOf(u2));
            }
            roster.add(new OpenVillageScreenMessage.RecruitInfo(u2.getType(), u2.getLevel(), armour, weaponId, u2.getId().equals(v.getLeaderRef()), u2.getRole(), u2.getParty(), VillageScreenData.titleOf(v, u2)));
        }
        return roster;
    }

    private static String titleOf(FactionData v, RecruitUnit u) {
        if (u.getId().equals(v.getLeaderRef())) {
            return v.getName() + (v.isCapital() ? " King" : " Leader");
        }
        if (u.getRole() == 2) {
            return "Royal Guard";
        }
        return "";
    }

    @Nullable
    private static AbstractRecruitEntity liveEntityFor(ServerLevel level, FactionData v, RecruitUnit u) {
        AbstractRecruitEntity r;
        Entity entity;
        UUID entityId = MaterializationManager.entityIdForUnit(v.getId(), u.getId());
        if (entityId != null && (entity = level.getEntity(entityId)) instanceof AbstractRecruitEntity && (r = (AbstractRecruitEntity)entity).isAlive()) {
            return r;
        }
        return null;
    }

    private static String idOf(ItemStack stack) {
        return stack.isEmpty() ? "" : String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static String idOf(@Nullable Item item) {
        return item == null ? "" : String.valueOf(BuiltInRegistries.ITEM.getKey(item));
    }

    private static List<String> builtTypesOf(FactionData v) {
        ArrayList<String> built = new ArrayList<String>();
        for (StructureSlot slot : v.getStructures()) {
            if (!slot.isBuilt() || !slot.isPlaced()) continue;
            built.add(slot.getType());
        }
        return built;
    }

    private static int buildEtaSeconds(FactionData v, StructureSlot slot) {
        int emLeft;
        int perStep = (Integer)RecruitsVillagesConfig.STRUCTURE_PROGRESS_PER_STEP.get();
        int emPerStep = (Integer)RecruitsVillagesConfig.EMERALDS_PER_STEP.get();
        int cost = Economy.structureCost(slot.getType());
        int progressLeft = Math.max(0, (Integer)RecruitsVillagesConfig.STRUCTURE_THRESHOLD.get() - slot.getBuildProgress());
        int n = emLeft = slot.isConstructionPaid() ? 0 : Math.max(0, cost - v.getEmeralds());
        if (progressLeft > 0 && perStep <= 0) {
            return -1;
        }
        if (emLeft > 0 && emPerStep <= 0) {
            return -1;
        }
        int emSteps = emPerStep > 0 ? VillageScreenData.ceilDiv(emLeft, emPerStep) : 0;
        int steps = Math.max(VillageScreenData.ceilDiv(progressLeft, perStep), emSteps);
        return VillageScreenData.stepsToSeconds(Math.max(1, steps));
    }

    private static int buildShortfall(ServerLevel level, FactionData v, StructureSlot slot) {
        if (slot.isUpgrading()) {
            if (slot.isUpgradePaid()) {
                return 0;
            }
            int cost = Economy.structureCost("house_upgrade");
            return Math.max(0, cost - v.getEmeralds());
        }
        if (slot.isConstructionPaid()) {
            return 0;
        }
        int cost = Economy.structureCost(slot.getType()) + VillageScreenData.chunkCostOf(level, v, slot);
        return Math.max(0, cost - v.getEmeralds());
    }

    private static int stepsToSeconds(int steps) {
        return steps * (Integer)RecruitsVillagesConfig.SIM_INTERVAL_TICKS.get() / 20;
    }

    private static int ceilDiv(int amount, int perStep) {
        if (amount <= 0) {
            return 0;
        }
        return perStep <= 0 ? 0 : (amount + perStep - 1) / perStep;
    }

    @Nullable
    private static StructureSlot firstUnbuilt(FactionData v) {
        for (StructureSlot slot : v.getStructures()) {
            if (slot.isBuilt()) continue;
            return slot;
        }
        return null;
    }

    @Nullable
    private static StructureSlot pendingBuilding(FactionData v) {
        StructureSlot underway = null;
        for (StructureSlot s : v.getStructures()) {
            if (s.isPlaced() || s.getType().equals("town_hall")) continue;
            if (s.isBuilt()) {
                return s;
            }
            if (underway != null) continue;
            underway = s;
        }
        if (underway != null) {
            return underway;
        }
        for (StructureSlot s : v.getStructures()) {
            if (!s.isUpgrading()) continue;
            return s;
        }
        return null;
    }

    private static int chunkCostOf(ServerLevel level, FactionData v, @Nullable StructureSlot slot) {
        if (slot == null || slot.isPlaced()) {
            return 0;
        }
        if (slot.isConstructionPaid()) {
            return slot.getLandCost();
        }
        boolean free = v.getConstructedBuildings() < (Integer)RecruitsVillagesConfig.FIRST_FREE_BUILDINGS.get();
        return free ? 0 : (Integer)RecruitsVillagesConfig.LAND_COST_ESTIMATE.get();
    }

    private VillageScreenData() {
    }
}

