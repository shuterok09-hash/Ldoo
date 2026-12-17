/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.faction.VillageFounder;
import com.diego.recruitsvillages.faction.VillageNames;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.sim.OfflineSimulation;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="recruitsvillages")
public final class NaturalGeneration {
    private static int counter;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!((Boolean)RecruitsVillagesConfig.NATURAL_GEN_ENABLED.get()).booleanValue()) {
            return;
        }
        if (++counter < (Integer)RecruitsVillagesConfig.GEN_SCAN_INTERVAL_TICKS.get()) {
            return;
        }
        counter = 0;
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        ServerLevel level = server.m_129783_();
        if (level.m_6907_().isEmpty()) {
            return;
        }
        int spacing = (Integer)RecruitsVillagesConfig.VILLAGE_SPACING_CHUNKS.get();
        int separation = Math.min((Integer)RecruitsVillagesConfig.VILLAGE_SEPARATION_CHUNKS.get(), spacing - 1);
        int scanR = (Integer)RecruitsVillagesConfig.GEN_SCAN_RADIUS_CHUNKS.get();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(server);
        for (ServerPlayer player : level.m_6907_()) {
            int pcx = player.m_20183_().m_123341_() >> 4;
            int pcz = player.m_20183_().m_123343_() >> 4;
            int rxMin = Math.floorDiv(pcx - scanR, spacing);
            int rxMax = Math.floorDiv(pcx + scanR, spacing);
            int rzMin = Math.floorDiv(pcz - scanR, spacing);
            int rzMax = Math.floorDiv(pcz + scanR, spacing);
            for (int rx = rxMin; rx <= rxMax; ++rx) {
                for (int rz = rzMin; rz <= rzMax; ++rz) {
                    if (data.isRegionProcessed(rx, rz)) continue;
                    NaturalGeneration.tryRegion(level, data, rx, rz, spacing, separation);
                }
            }
        }
    }

    private static void tryRegion(ServerLevel level, LivingVillagesSavedData data, int regionX, int regionZ, int spacing, int separation) {
        long seed = level.m_7328_() ^ (long)((Integer)RecruitsVillagesConfig.VILLAGE_SALT.get()).intValue();
        long cellSeed = seed ^ (long)regionX * 341873128712L ^ (long)regionZ * 132897987541L;
        Random rng = new Random(cellSeed);
        int range = Math.max(1, spacing - separation);
        int candChunkX = regionX * spacing + rng.nextInt(range);
        int candChunkZ = regionZ * spacing + rng.nextInt(range);
        ServerChunkCache chunks = level.m_7726_();
        int rr = (Integer)RecruitsVillagesConfig.CREATE_RENDER_RADIUS_CHUNKS.get();
        for (int dx = -rr; dx <= rr; ++dx) {
            for (int dz = -rr; dz <= rr; ++dz) {
                if (chunks.m_5563_(candChunkX + dx, candChunkZ + dz)) continue;
                return;
            }
        }
        data.markRegionProcessed(regionX, regionZ);
        int cx = (candChunkX << 4) + 8;
        int cz = (candChunkZ << 4) + 8;
        int cy = level.m_6924_(Heightmap.Types.OCEAN_FLOOR, cx, cz);
        BlockPos center = new BlockPos(cx, cy, cz);
        if (!NaturalGeneration.isSuitable(level, data, center)) {
            return;
        }
        String name = VillageNames.forRegion(regionX, regionZ);
        FactionData faction = VillageFounder.found(level, name, center, true);
        NaturalGeneration.applyCatchupProgress(level, data, faction);
        RecruitsVillages.LOGGER.info("Natural generation founded '{}' at {} (region {},{})", new Object[]{name, center.m_123344_(), regionX, regionZ});
    }

    private static void applyCatchupProgress(ServerLevel level, LivingVillagesSavedData data, FactionData faction) {
        if (!((Boolean)RecruitsVillagesConfig.NEW_VILLAGE_CATCHUP.get()).booleanValue()) {
            return;
        }
        long elapsed = data.getElapsedSteps();
        if (elapsed <= 0L) {
            return;
        }
        double min = (Double)RecruitsVillagesConfig.CATCHUP_MIN_MULT.get();
        double max = Math.max(min, (Double)RecruitsVillagesConfig.CATCHUP_MAX_MULT.get());
        Random rng = new Random(faction.getId().getMostSignificantBits() ^ faction.getId().getLeastSignificantBits());
        double mult = min + rng.nextDouble() * (max - min);
        int steps = (int)Math.min((long)((Integer)RecruitsVillagesConfig.CATCHUP_MAX_STEPS.get()).intValue(), Math.round((double)elapsed * mult));
        if (steps <= 0) {
            return;
        }
        for (int i = 0; i < steps; ++i) {
            OfflineSimulation.advance(level, faction, true);
        }
        RecruitsVillages.LOGGER.info("Catch-up: '{}' born with {} step(s) of progress (world age {} x {})", new Object[]{faction.getName(), steps, elapsed, String.format("%.2f", mult)});
    }

    private static boolean isSuitable(ServerLevel level, LivingVillagesSavedData data, BlockPos center) {
        Holder biome = level.m_204166_(center);
        boolean biomeOk = false;
        for (String entry : (List)RecruitsVillagesConfig.GEN_BIOME_TAGS.get()) {
            String id = entry.startsWith("#") ? entry.substring(1) : entry;
            ResourceLocation rl = ResourceLocation.m_135820_((String)id);
            if (rl == null || !biome.m_203656_(TagKey.m_203882_((ResourceKey)Registries.f_256952_, (ResourceLocation)rl)) && !biome.m_203565_(ResourceKey.m_135785_((ResourceKey)Registries.f_256952_, (ResourceLocation)rl))) continue;
            biomeOk = true;
            break;
        }
        if (!biomeOk) {
            return false;
        }
        int s = Math.min((Integer)RecruitsVillagesConfig.GEN_PLOT_CHECK_RADIUS.get(), 20);
        int h = s / 2;
        int[][] pts = new int[][]{{0, 0}, {s, 0}, {-s, 0}, {0, s}, {0, -s}, {h, h}, {h, -h}, {-h, h}, {-h, -h}};
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int[] p : pts) {
            int z;
            int worldTop;
            int x = center.m_123341_() + p[0];
            if (!level.m_6425_(new BlockPos(x, (worldTop = level.m_6924_(Heightmap.Types.WORLD_SURFACE, x, z = center.m_123343_() + p[1])) - 1, z)).m_76178_()) {
                return false;
            }
            int g = StructurePlacer.terrainGround(level, x, z);
            min = Math.min(min, g);
            max = Math.max(max, g);
        }
        if (max - min > (Integer)RecruitsVillagesConfig.GEN_MAX_HEIGHT_VARIANCE.get()) {
            return false;
        }
        double minDist = (Double)RecruitsVillagesConfig.GEN_MIN_VILLAGE_DISTANCE.get();
        double minDistSqr = minDist * minDist;
        for (FactionData f : data.getFactions()) {
            if (f.isPlayerFaction() || !(center.m_123331_((Vec3i)f.getCenterPos()) < minDistSqr)) continue;
            return false;
        }
        return true;
    }

    private NaturalGeneration() {
    }
}

