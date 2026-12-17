/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.Patrol;
import com.diego.recruitsvillages.materialize.RecruitGear;
import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class LeaderAI {
    private static long lastLogMs;

    public static void tick(MinecraftServer server) {
        boolean log = System.currentTimeMillis() - lastLogMs > 10000L;
        StringBuilder summary = log ? new StringBuilder() : null;
        for (UUID factionId : MaterializationManager.activeFactionIds()) {
            FactionData faction;
            ServerLevel level = MaterializationManager.levelOf(factionId);
            if (level == null || (faction = LivingVillagesSavedData.get(level).getFaction(factionId)) == null) continue;
            try {
                LeaderAI.tickFaction(level, faction, summary);
            }
            catch (Exception e) {
                RecruitsVillages.LOGGER.error("LeaderAI failed for faction '{}'", (Object)faction.getName(), (Object)e);
            }
        }
        if (log && summary != null && summary.length() > 0) {
            lastLogMs = System.currentTimeMillis();
            RecruitsVillages.LOGGER.info("LeaderAI:{}", (Object)summary);
        }
    }

    private static void tickFaction(ServerLevel level, FactionData faction, @Nullable StringBuilder summary) {
        List<AbstractRecruitEntity> army = LeaderAI.liveArmy(level, faction);
        if (army.isEmpty()) {
            return;
        }
        WarManager.DeployBinding binding = WarManager.deployBinding(level, faction.getId());
        boolean deploying = binding != null && !binding.committed().isEmpty();
        BlockPos homeCenter = faction.getCenterPos();
        Set<UUID> deployed = deploying ? binding.committed() : null;
        BlockPos defendCenter = WarManager.defendHomeCenter(level, faction.getId());
        double leash = (Double)RecruitsVillagesConfig.LEADER_LEASH_RADIUS.get();
        double holdRadius = (Double)RecruitsVillagesConfig.SIEGE_HOLD_RADIUS.get();
        int claimRadius = ((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8;
        int homeRange = (Integer)RecruitsVillagesConfig.LEADER_DEFENCE_RANGE.get();
        boolean atWar = WarManager.isAtWar(faction.getId());
        AbstractRecruitEntity leader = LeaderAI.resolveLeader(level, faction, army, atWar, deploying, deployed);
        if (leader != null) {
            LeaderAI.dressLeader(leader, faction);
        }
        Map<AbstractRecruitEntity, RecruitUnit> units = LeaderAI.unitIndex(faction, army);
        for (Map.Entry<AbstractRecruitEntity, RecruitUnit> e : units.entrySet()) {
            AbstractRecruitEntity body = e.getKey();
            int role = e.getValue().getRole();
            if (role == 2) {
                LeaderAI.dressGuard(body);
                continue;
            }
            if (role != 0 || body == leader || body.getCustomName() == null) continue;
            body.setCustomName(null);
            body.setCustomNameVisible(false);
        }
        int sieging = 0;
        int following = 0;
        int home = 0;
        HashSet<AbstractRecruitEntity> handled = new HashSet<AbstractRecruitEntity>();
        for (AbstractRecruitEntity abstractRecruitEntity : army) {
            if (defendCenter != null) {
                LeaderAI.siegeHold(abstractRecruitEntity, defendCenter, holdRadius, claimRadius);
                handled.add(abstractRecruitEntity);
                ++sieging;
                continue;
            }
            BlockPos siegeTarget = WarManager.siegeTargetFor(level, abstractRecruitEntity.getUUID());
            if (siegeTarget != null) {
                LeaderAI.siegeHold(abstractRecruitEntity, siegeTarget, holdRadius, claimRadius);
                handled.add(abstractRecruitEntity);
                ++sieging;
                continue;
            }
            if (!WarManager.isMustered(abstractRecruitEntity.getUUID())) continue;
            LeaderAI.siegeHold(abstractRecruitEntity, homeCenter, holdRadius, claimRadius);
            handled.add(abstractRecruitEntity);
            ++sieging;
        }
        if (((Boolean)RecruitsVillagesConfig.PATROL_ENABLED.get()).booleanValue()) {
            for (Map.Entry entry : LeaderAI.parties(units, army).entrySet()) {
                List members = (List)entry.getValue();
                AbstractRecruitEntity head = LeaderAI.partyHead(units, members);
                if (head == null) continue;
                if (members.stream().anyMatch(handled::contains)) continue;
                LeaderAI.patrolParty(level, faction, (Integer)entry.getKey(), head, members);
                handled.addAll(members);
                following += members.size() - 1;
            }
        }
        for (AbstractRecruitEntity abstractRecruitEntity : army) {
            if (handled.contains(abstractRecruitEntity)) continue;
            LeaderAI.garrison(abstractRecruitEntity, homeCenter, homeRange, leash);
            ++home;
        }
        if (summary != null) {
            summary.append(" [").append(faction.getName()).append(": army=").append(army.size()).append(deploying ? " DEPLOYED" : " home").append(atWar ? " atWar" : "").append(" leader=").append(leader == null ? "none" : leader.getUUID().toString().substring(0, 8)).append(" front=").append(sieging).append(" follow=").append(following).append(" garrison=").append(home).append("]");
        }
    }

    private static Map<Integer, List<AbstractRecruitEntity>> parties(Map<AbstractRecruitEntity, RecruitUnit> units, List<AbstractRecruitEntity> army) {
        TreeMap<Integer, List<AbstractRecruitEntity>> parties = new TreeMap<Integer, List<AbstractRecruitEntity>>();
        for (AbstractRecruitEntity r : army) {
            RecruitUnit unit = units.get(r);
            if (unit == null || !unit.hasParty()) continue;
            parties.computeIfAbsent(unit.getParty(), k -> new ArrayList()).add(r);
        }
        return parties;
    }

    @Nullable
    private static AbstractRecruitEntity partyHead(Map<AbstractRecruitEntity, RecruitUnit> units, List<AbstractRecruitEntity> members) {
        for (AbstractRecruitEntity r : members) {
            RecruitUnit unit = units.get(r);
            if (unit == null || !unit.isPartyHead()) continue;
            return r;
        }
        return null;
    }

    private static Map<AbstractRecruitEntity, RecruitUnit> unitIndex(FactionData faction, List<AbstractRecruitEntity> army) {
        HashMap<UUID, RecruitUnit> byId = new HashMap<UUID, RecruitUnit>();
        for (RecruitUnit u : faction.getRoster()) {
            byId.put(u.getId(), u);
        }
        HashMap<AbstractRecruitEntity, RecruitUnit> index = new HashMap<AbstractRecruitEntity, RecruitUnit>();
        for (AbstractRecruitEntity r : army) {
            UUID unitId = MaterializationManager.unitIdForEntity(faction.getId(), r.getUUID());
            RecruitUnit unit = unitId == null ? null : (RecruitUnit)byId.get(unitId);
            if (unit == null) continue;
            index.put(r, unit);
        }
        return index;
    }

    private static void patrolParty(ServerLevel level, FactionData faction, int party, AbstractRecruitEntity head, List<AbstractRecruitEntity> members) {
        BlockPos home = faction.getCenterPos();
        int range = Math.max((Integer)RecruitsVillagesConfig.LEADER_DEFENCE_RANGE.get(), (Integer)RecruitsVillagesConfig.VILLAGE_BUILD_RADIUS.get() + 16);
        for (AbstractRecruitEntity abstractRecruitEntity : members) {
            abstractRecruitEntity.restrictTo(home, range);
            LeaderAI.releaseHold(abstractRecruitEntity);
        }
        LivingEntity quarry = LeaderAI.spotted(members);
        if (quarry != null) {
            for (AbstractRecruitEntity r : members) {
                LivingEntity own = r.getTarget();
                if (own == null || !own.isAlive()) {
                    r.setTarget(quarry);
                }
                r.setShouldMovePos(false);
            }
            return;
        }
        Patrol.Order order = Patrol.tick(level, faction, party, head);
        if (order == null) {
            for (AbstractRecruitEntity r : members) {
                LeaderAI.leash(r, home, (Double)RecruitsVillagesConfig.LEADER_LEASH_RADIUS.get());
            }
            return;
        }
        if (order.resting()) {
            head.setShouldMovePos(false);
        } else {
            head.setMovePos(order.stop());
            head.setShouldMovePos(true);
        }
        double follow = (Double)RecruitsVillagesConfig.FOLLOW_RADIUS.get();
        for (AbstractRecruitEntity r : members) {
            if (r == head) continue;
            LeaderAI.followLeader(r, head, follow);
        }
    }

    @Nullable
    private static LivingEntity spotted(List<AbstractRecruitEntity> members) {
        for (AbstractRecruitEntity r : members) {
            LivingEntity target = r.getTarget();
            if (target == null || !target.isAlive()) continue;
            return target;
        }
        return null;
    }

    private static void siegeHold(AbstractRecruitEntity r, BlockPos holdCenter, double holdRadius, int claimRadius) {
        double d = LeaderAI.horizontalDistance(r, (double)holdCenter.getX() + 0.5, (double)holdCenter.getZ() + 0.5);
        int reach = Math.max(claimRadius, (int)Math.ceil(d) + 16);
        if (!r.hasRestriction() || !holdCenter.equals((Object)r.getRestrictCenter()) || r.getRestrictRadius() < (float)reach) {
            r.restrictTo(holdCenter, reach);
        }
        if (r.getTarget() != null && r.getTarget().isAlive()) {
            LeaderAI.releaseHold(r);
            r.setShouldMovePos(false);
            return;
        }
        LeaderAI.releaseHold(r);
        if (d > holdRadius) {
            r.setMovePos(holdCenter);
            r.setShouldMovePos(true);
        } else if (d < holdRadius * 0.6) {
            r.setShouldMovePos(false);
        }
    }

    private static void garrison(AbstractRecruitEntity r, BlockPos homeCenter, int range, double patrolRadius) {
        r.restrictTo(homeCenter, range);
        LeaderAI.releaseHold(r);
        LeaderAI.leash(r, homeCenter, patrolRadius);
    }

    private static void releaseHold(AbstractRecruitEntity r) {
        if (r.getShouldHoldPos()) {
            r.setShouldHoldPos(false);
            r.clearHoldPos();
        }
    }

    private static List<AbstractRecruitEntity> liveArmy(ServerLevel level, FactionData faction) {
        ArrayList<AbstractRecruitEntity> army = new ArrayList<AbstractRecruitEntity>();
        for (UUID entityId : MaterializationManager.spawnedEntities(faction.getId())) {
            AbstractRecruitEntity r;
            Entity entity = level.getEntity(entityId);
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
            army.add(r);
        }
        return army;
    }

    @Nullable
    private static AbstractRecruitEntity resolveLeader(ServerLevel level, FactionData faction, List<AbstractRecruitEntity> army, boolean atWar, boolean attacking, @Nullable Set<UUID> deployed) {
        AbstractRecruitEntity r;
        Entity entity;
        AbstractRecruitEntity current = null;
        UUID leaderEntityId = MaterializationManager.entityIdForUnit(faction.getId(), faction.getLeaderRef());
        if (leaderEntityId != null && (entity = level.getEntity(leaderEntityId)) instanceof AbstractRecruitEntity && (r = (AbstractRecruitEntity)entity).isAlive()) {
            current = r;
        }
        if (atWar) {
            if (attacking && deployed != null && current != null && !deployed.contains(current.getUUID())) {
                return null;
            }
            return current;
        }
        if (current != null) {
            return current;
        }
        if (faction.getLeaderUnit() != null) {
            return null;
        }
        return LeaderAI.promote(level, faction, army.get(0));
    }

    private static AbstractRecruitEntity promote(ServerLevel level, FactionData faction, AbstractRecruitEntity entity) {
        UUID unitId = MaterializationManager.unitIdForEntity(faction.getId(), entity.getUUID());
        if (unitId != null && !unitId.equals(faction.getLeaderRef())) {
            LeaderAI.dethrone(level, faction);
            faction.setLeaderRef(unitId);
            LeaderAI.commission(faction, unitId, entity);
            LivingVillagesSavedData.get(level).setDirty();
            RecruitsVillages.LOGGER.info("LeaderAI promoted a new leader for faction '{}'", (Object)faction.getName());
        }
        LeaderAI.dressLeader(entity, faction);
        return entity;
    }

    public static void dethrone(ServerLevel level, FactionData faction) {
        Entity entity;
        UUID entityId;
        UUID oldUnitId = faction.getLeaderRef();
        if (oldUnitId == null) {
            return;
        }
        for (RecruitUnit unit : faction.getRoster()) {
            if (!unit.getId().equals(oldUnitId)) continue;
            unit.setRole(0);
            unit.setParty(-1);
            break;
        }
        if ((entityId = MaterializationManager.entityIdForUnit(faction.getId(), oldUnitId)) != null && (entity = level.getEntity(entityId)) instanceof AbstractRecruitEntity) {
            AbstractRecruitEntity old = (AbstractRecruitEntity)entity;
            old.setCustomName(null);
            old.setCustomNameVisible(false);
        }
    }

    public static void commission(FactionData faction, @Nullable UUID unitId, @Nullable AbstractRecruitEntity entity) {
        if (unitId == null) {
            return;
        }
        for (RecruitUnit unit : faction.getRoster()) {
            if (!unit.getId().equals(unitId)) continue;
            RecruitGear.commissionLeader(unit);
            if (entity != null) {
                RecruitGear.apply(entity, unit);
            }
            return;
        }
    }

    private static void leash(AbstractRecruitEntity r, BlockPos anchor, double radius) {
        double d = LeaderAI.horizontalDistance(r, (double)anchor.getX() + 0.5, (double)anchor.getZ() + 0.5);
        if (d > radius) {
            r.setMovePos(anchor);
            r.setShouldMovePos(true);
        } else if (d < radius * 0.6) {
            r.setShouldMovePos(false);
        }
    }

    private static void followLeader(AbstractRecruitEntity r, AbstractRecruitEntity leader, double radius) {
        double d = LeaderAI.horizontalDistance(r, leader.getX(), leader.getZ());
        if (d > radius) {
            r.setMovePos(leader.blockPosition());
            r.setShouldMovePos(true);
        } else if (d < radius * 0.6) {
            r.setShouldMovePos(false);
        }
    }

    private static double horizontalDistance(AbstractRecruitEntity r, double x, double z) {
        double dx = r.getX() - x;
        double dz = r.getZ() - z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static void dressLeader(AbstractRecruitEntity leader, FactionData faction) {
        String title = faction.isCapital() ? " King" : " Leader";
        MutableComponent name = Component.literal((String)(faction.getName() + title));
        if (!name.equals(leader.getCustomName())) {
            leader.setCustomName((Component)name);
        }
        leader.setCustomNameVisible(true);
    }

    public static void dressGuard(AbstractRecruitEntity guard) {
        MutableComponent name = Component.literal((String)"Royal Guard");
        if (!name.equals(guard.getCustomName())) {
            guard.setCustomName((Component)name);
        }
        guard.setCustomNameVisible(true);
    }

    private LeaderAI() {
    }
}

