/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.war;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.war.WarManager;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.sim.SimulationTicker;
import com.talhanation.recruits.SiegeEvent;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class WarEvents {
    private static int counter;

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        counter = 0;
        WarManager.resetRuntimeState();
        MaterializationManager.resetRuntimeState();
        SimulationTicker.resetRuntimeState();
        int want = (Integer)RecruitsVillagesConfig.SIEGE_TRIGGER_RECRUITS.get();
        try {
            if ((Integer)RecruitsServerConfig.SiegeClaimsRecruitsAmount.get() != want) {
                RecruitsServerConfig.SiegeClaimsRecruitsAmount.set(want);
                RecruitsVillages.LOGGER.info("Set Recruits SiegeClaimsRecruitsAmount to {} (siege trigger)", (Object)want);
            }
        }
        catch (Exception e) {
            RecruitsVillages.LOGGER.warn("Could not set Recruits siege threshold; leaving it at default", (Throwable)e);
        }
        if (((Boolean)RecruitsVillagesConfig.DISABLE_NOBLES.get()).booleanValue()) {
            try {
                if (((Boolean)RecruitsServerConfig.NobleVillagerSpawn.get()).booleanValue()) {
                    RecruitsServerConfig.NobleVillagerSpawn.set(false);
                    RecruitsVillages.LOGGER.info("Disabled Recruits Noble villager spawning");
                }
            }
            catch (Exception e) {
                RecruitsVillages.LOGGER.warn("Could not disable Noble villager spawning", (Throwable)e);
            }
        }
        if (((Boolean)RecruitsVillagesConfig.SIEGE_ALLOW_NO_OWNER.get()).booleanValue()) {
            try {
                if (((Boolean)RecruitsServerConfig.SiegeRequiresOwnerOnline.get()).booleanValue()) {
                    RecruitsServerConfig.SiegeRequiresOwnerOnline.set(false);
                    RecruitsVillages.LOGGER.info("Disabled Recruits SiegeRequiresOwnerOnline (AI sieges can resolve)");
                }
            }
            catch (Exception e) {
                RecruitsVillages.LOGGER.warn("Could not disable SiegeRequiresOwnerOnline", (Throwable)e);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        Level level = event.getEntity().level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof AbstractRecruitEntity) {
            AbstractRecruitEntity recruit = (AbstractRecruitEntity)livingEntity;
            WarManager.onRecruitDeath(level2, recruit.getUUID());
        } else {
            livingEntity = event.getEntity();
            if (livingEntity instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer)livingEntity;
                WarManager.onPlayerDeath(level2, player.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onSiegeStart(SiegeEvent.Start event) {
        if (event.getLevel() != null) {
            WarManager.onSiegeStart(event.getLevel(), event.getClaim());
        }
    }

    @SubscribeEvent
    public static void onSiegeEnd(SiegeEvent.End event) {
        if (event.getLevel() != null) {
            WarManager.onSiegeEnd(event.getLevel(), event.getClaim());
        }
    }

    @SubscribeEvent
    public static void onSiegeSuccess(SiegeEvent.Success event) {
        if (event.getLevel() != null) {
            WarManager.onSiegeSuccess(event.getLevel(), event.getClaim());
        }
    }

    @SubscribeEvent
    public static void onSiegeTick(SiegeEvent.Tick event) {
        double mult = (Double)RecruitsVillagesConfig.SIEGE_DAMAGE_MULTIPLIER.get();
        if (mult != 1.0) {
            event.setDamage((int)Math.ceil((double)event.getDamage() * mult));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int interval;
        MinecraftServer running = event.getServer();
        if (running != null) {
            WarManager.tick(running.overworld());
        }
        if (++counter < (interval = (Integer)RecruitsVillagesConfig.AI_WAR_INTERVAL_STEPS.get() * (Integer)RecruitsVillagesConfig.SIM_INTERVAL_TICKS.get())) {
            return;
        }
        counter = 0;
        MinecraftServer server = event.getServer();
        if (server != null) {
            WarManager.considerAiWars(server.overworld());
        }
    }

    private WarEvents() {
    }
}

