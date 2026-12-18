/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageMarkersMessage;
import com.diego.recruitsvillages.sim.OfflineSimulation;
import com.diego.recruitsvillages.sim.Relations;
import com.diego.recruitsvillages.war.WarManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class SimulationTicker {
    private static int counter;
    private static final Set<UUID> FAILED;

    public static void resetRuntimeState() {
        counter = 0;
        FAILED.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++counter < (Integer)RecruitsVillagesConfig.SIM_INTERVAL_TICKS.get()) {
            return;
        }
        counter = 0;
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        LivingVillagesSavedData data = LivingVillagesSavedData.get(server);
        if (data.size() == 0) {
            return;
        }
        ServerLevel overworld = server.overworld();
        data.tickElapsed();
        for (FactionData faction : new ArrayList<FactionData>(data.getFactions())) {
            if (faction.isPlayerFaction()) continue;
            try {
                OfflineSimulation.advance(overworld, faction);
            }
            catch (Exception | LinkageError e) {
                if (!FAILED.add(faction.getId())) continue;
                RecruitsVillages.LOGGER.error("Simulation step failed for village '{}' \u2014 skipping it this step; the rest of the world is unaffected. This is reported once per village.", (Object)faction.getName(), (Object)e);
            }
        }
        WarManager.tickAbstractSieges(overworld);
        Relations.tick(overworld);
        if (!server.getPlayerList().getPlayers().isEmpty()) {
            RVNetwork.sendToAll(VillageMarkersMessage.of(overworld));
        }
        data.setDirty();
    }

    private SimulationTicker() {
    }

    static {
        FAILED = new HashSet<UUID>();
    }
}

