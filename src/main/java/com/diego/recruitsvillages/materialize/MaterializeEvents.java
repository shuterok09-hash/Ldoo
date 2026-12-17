/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.materialize.CivilianMaterializer;
import com.diego.recruitsvillages.materialize.LeaderAI;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.RecruitMaterializer;
import com.diego.recruitsvillages.materialize.Smith;
import com.diego.recruitsvillages.materialize.WorkerAI;
import com.diego.recruitsvillages.sim.Leveling;
import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayList;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="recruitsvillages")
public final class MaterializeEvents {
    private static int counter;
    private static int leaderCounter;
    private static int liveSyncCounter;
    private static int garrisonSweepCounter;
    private static final int GARRISON_SWEEP_TICKS = 600;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LiveEffects.tickSounds();
        MaterializeEvents.tickSmiths(event.getServer());
        MinecraftServer running = event.getServer();
        if (running != null && ++leaderCounter >= (Integer)RecruitsVillagesConfig.LEADER_AI_INTERVAL_TICKS.get()) {
            leaderCounter = 0;
            if (MaterializationManager.activeCount() > 0) {
                LeaderAI.tick(running);
                WorkerAI.tick(running);
            }
        }
        if (running != null && ++liveSyncCounter >= (Integer)RecruitsVillagesConfig.LIVE_SYNC_INTERVAL_TICKS.get()) {
            liveSyncCounter = 0;
            MaterializeEvents.liveSyncActive(running);
        }
        if (++counter < (Integer)RecruitsVillagesConfig.PROXIMITY_INTERVAL_TICKS.get()) {
            return;
        }
        counter = 0;
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        ServerLevel overworld = server.m_129783_();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(server);
        if (data.size() == 0) {
            return;
        }
        double renderRadius = (double)server.m_6846_().m_11312_() * 16.0;
        double radius = Math.max((Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get(), renderRadius);
        double demat = radius + (Double)RecruitsVillagesConfig.DEMATERIALIZE_BUFFER.get();
        double radiusSqr = radius * radius;
        double dematSqr = demat * demat;
        for (FactionData faction : new ArrayList<FactionData>(data.getFactions())) {
            if (faction.isPlayerFaction()) continue;
            double nearestSqr = MaterializeEvents.nearestPlayerDistSqr(overworld, faction.getCenterPos());
            boolean active = MaterializationManager.isManaged(faction.getId());
            if (!active && nearestSqr <= radiusSqr) {
                MaterializationManager.materialize(overworld, faction);
                continue;
            }
            if (!active || !(nearestSqr > dematSqr)) continue;
            if (WarManager.isAtWar(faction.getId())) {
                WarManager.settleDematerializedSiege(overworld, faction.getId());
                if (WarManager.isAtWar(faction.getId())) continue;
            }
            if (!MaterializationManager.isManaged(faction.getId())) continue;
            MaterializationManager.dematerialize(faction);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        MaterializeEvents.creditKill(event);
        if (event.getEntity() instanceof AbstractRecruitEntity) {
            MaterializationManager.onRecruitDeath(event.getEntity().m_20148_());
        } else {
            MaterializationManager.onWorkerDeath(event.getEntity().m_20148_());
            MaterializationManager.onVillagerDeath(event.getEntity().m_20148_());
        }
    }

    private static void creditKill(LivingDeathEvent event) {
        Entity entity = event.getSource().m_7639_();
        if (!(entity instanceof AbstractRecruitEntity)) {
            return;
        }
        AbstractRecruitEntity killer = (AbstractRecruitEntity)entity;
        if (killer.getIsOwned()) {
            return;
        }
        Level level = killer.m_9236_();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        UUID factionId = MaterializationManager.factionOf(killer.m_20148_());
        if (factionId == null) {
            return;
        }
        FactionData faction = LivingVillagesSavedData.get(level2).getFaction(factionId);
        if (faction == null) {
            return;
        }
        RecruitUnit unit = MaterializationManager.unitOf(faction, killer.m_20148_());
        if (unit == null) {
            return;
        }
        int xp = event.getEntity() instanceof Player ? (Integer)RecruitsVillagesConfig.XP_PER_PLAYER_KILL.get() : (Integer)RecruitsVillagesConfig.XP_PER_KILL.get();
        if (Leveling.award(unit, xp) > 0) {
            killer.setXpLevel(unit.getLevel());
            killer.makeLevelUpSound();
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        MaterializeEvents.blockRecruitInteraction((PlayerInteractEvent)event, event.getTarget());
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        MaterializeEvents.blockRecruitInteraction((PlayerInteractEvent)event, event.getTarget());
    }

    private static void blockRecruitInteraction(PlayerInteractEvent event, Entity target) {
        if (target instanceof AbstractRecruitEntity && MaterializationManager.isTrackedRecruit(target.m_20148_())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        Mob mob;
        if (event.getLevel().m_5776_()) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof AbstractRecruitEntity) {
            AbstractRecruitEntity recruit = (AbstractRecruitEntity)entity;
            if (((Boolean)RecruitsVillagesConfig.RECRUITS_NEVER_SLEEP.get()).booleanValue()) {
                RecruitMaterializer.forbidSleep(recruit);
            }
            return;
        }
        entity = event.getEntity();
        if (!(entity instanceof Mob) || !(mob = (Mob)entity).m_6162_()) {
            return;
        }
        if (mob.m_6095_() != CivilianMaterializer.civilianType()) {
            return;
        }
        if (MaterializationManager.isOnVillageGrounds((LevelAccessor)event.getLevel(), mob.m_20183_())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MaterializationManager.dematerializeAll();
    }

    private static void tickSmiths(@Nullable MinecraftServer server) {
        if (server == null || MaterializationManager.activeCount() == 0) {
            return;
        }
        LivingVillagesSavedData data = LivingVillagesSavedData.get(server);
        for (UUID factionId : MaterializationManager.activeFactionIds()) {
            if (!MaterializationManager.isMaterialized(factionId)) continue;
            ServerLevel level = MaterializationManager.levelOf(factionId);
            FactionData faction = data.getFaction(factionId);
            if (level == null || faction == null) continue;
            Smith.advance(level, faction, 1, true);
        }
    }

    @SubscribeEvent
    public static void onArmourStandInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        if (Smith.isSmithDisplay(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onArmourStandInteractPlain(PlayerInteractEvent.EntityInteract event) {
        if (Smith.isSmithDisplay(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onArmourStandAttack(AttackEntityEvent event) {
        if (Smith.isSmithDisplay(event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onArmourStandHurt(LivingAttackEvent event) {
        if (Smith.isSmithDisplay((Entity)event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void liveSyncActive(MinecraftServer server) {
        boolean sweep;
        if (MaterializationManager.activeCount() == 0) {
            return;
        }
        LivingVillagesSavedData data = LivingVillagesSavedData.get(server);
        boolean bl = sweep = ++garrisonSweepCounter >= 600 / (Integer)RecruitsVillagesConfig.LIVE_SYNC_INTERVAL_TICKS.get();
        if (sweep) {
            garrisonSweepCounter = 0;
        }
        for (UUID factionId : MaterializationManager.activeFactionIds()) {
            FactionData faction = data.getFaction(factionId);
            if (faction == null) continue;
            ServerLevel level = MaterializationManager.levelOf(factionId);
            if (sweep && level != null) {
                MaterializationManager.reconcileGarrison(level, faction);
            }
            MaterializationManager.liveSync(faction);
        }
    }

    private static double nearestPlayerDistSqr(ServerLevel level, BlockPos center) {
        Vec3 c = center.m_252807_();
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.m_6907_()) {
            double d = player.m_20275_(c.f_82479_, c.f_82480_, c.f_82481_);
            if (!(d < best)) continue;
            best = d;
        }
        return best;
    }

    private MaterializeEvents() {
    }
}

