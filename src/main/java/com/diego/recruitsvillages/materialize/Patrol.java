/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class Patrol {
    private static final double ARRIVE_RADIUS = 4.0;
    private static final int STALL_TICKS = 100;
    private static final Map<UUID, Route> ROUTES = new HashMap<UUID, Route>();
    private static final Map<UUID, Map<Integer, Progress>> PROGRESS = new HashMap<UUID, Map<Integer, Progress>>();

    @Nullable
    public static Order tick(ServerLevel level, FactionData faction, int party, AbstractRecruitEntity head) {
        BlockPos stop;
        double d;
        boolean arrived;
        List<BlockPos> stops = Patrol.route(level, faction);
        if (stops.isEmpty()) {
            return null;
        }
        Map village = PROGRESS.computeIfAbsent(faction.getId(), k -> new HashMap());
        Progress p = (Progress)village.get(party);
        if (p == null) {
            p = new Progress();
            p.stop = Patrol.free(village, party, 0, stops.size());
            village.put(party, p);
        }
        if (p.stop >= stops.size()) {
            Patrol.advance(village, party, p, p.stop, stops.size());
        }
        boolean bl = arrived = (d = head.m_20275_((double)(stop = stops.get(p.stop)).m_123341_() + 0.5, head.m_20186_(), (double)stop.m_123343_() + 0.5)) <= 16.0 || head.reachedMovePos && d <= 64.0;
        if (!arrived) {
            p.dwell = 0;
            int step = (Integer)RecruitsVillagesConfig.LEADER_AI_INTERVAL_TICKS.get();
            if (d < p.best - 1.0) {
                p.best = d;
                p.stalled = 0;
            } else if ((p.stalled += step) >= 100) {
                Patrol.advance(village, party, p, p.stop + 1, stops.size());
                return new Order(stops.get(p.stop), false);
            }
            return new Order(stop, false);
        }
        head.reachedMovePos = false;
        p.dwell += ((Integer)RecruitsVillagesConfig.LEADER_AI_INTERVAL_TICKS.get()).intValue();
        if (p.dwell < (Integer)RecruitsVillagesConfig.PATROL_DWELL_TICKS.get()) {
            return new Order(stop, true);
        }
        Patrol.advance(village, party, p, p.stop + 1, stops.size());
        return new Order(stops.get(p.stop), false);
    }

    private static void advance(Map<Integer, Progress> village, int party, Progress p, int from, int stops) {
        p.stop = Patrol.free(village, party, from, stops);
        p.dwell = 0;
        p.best = Double.MAX_VALUE;
        p.stalled = 0;
    }

    public static void forget(UUID factionId) {
        ROUTES.remove(factionId);
        PROGRESS.remove(factionId);
    }

    private static int free(Map<Integer, Progress> village, int party, int from, int stops) {
        for (int i = 0; i < stops; ++i) {
            int candidate = Math.floorMod(from + i, stops);
            if (Patrol.claimed(village, party, candidate)) continue;
            return candidate;
        }
        return Math.floorMod(from, stops);
    }

    private static boolean claimed(Map<Integer, Progress> village, int party, int stop) {
        for (Map.Entry<Integer, Progress> e : village.entrySet()) {
            if (e.getKey() == party || e.getValue().stop != stop) continue;
            return true;
        }
        return false;
    }

    private static List<BlockPos> route(ServerLevel level, FactionData faction) {
        ArrayList<StructureSlot> standing = new ArrayList<StructureSlot>();
        for (StructureSlot s : faction.getStructures()) {
            if (!s.isBuilt() || !s.isPlaced()) continue;
            standing.add(s);
        }
        Route cached = ROUTES.get(faction.getId());
        if (cached != null && cached.buildings() == standing.size()) {
            return cached.stops();
        }
        ArrayList<BlockPos> stops = new ArrayList<BlockPos>(standing.size());
        for (StructureSlot s : standing) {
            Vec3 door = StructurePlacer.doorstepOf(level, faction, s);
            stops.add(BlockPos.m_274446_((Position)door));
        }
        ROUTES.put(faction.getId(), new Route(standing.size(), stops));
        return stops;
    }

    private Patrol() {
    }

    private static final class Progress {
        int stop;
        int dwell;
        double best = Double.MAX_VALUE;
        int stalled;

        private Progress() {
        }
    }

    public record Order(BlockPos stop, boolean resting) {
    }

    private record Route(int buildings, List<BlockPos> stops) {
    }
}

