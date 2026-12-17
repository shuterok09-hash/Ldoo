/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.Beds;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.MineShaft;
import com.diego.recruitsvillages.materialize.SafeSpawn;
import com.diego.recruitsvillages.sim.Economy;
import com.diego.recruitsvillages.sim.Jobs;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class StructurePlacer {
    private static final int PLACE_FLAGS = 34;
    private static final Vec3i PLACEHOLDER_SIZE = new Vec3i(5, 4, 5);
    private static final int ROAD_WIDTH = 3;
    private static final int HOUSE_SPUR_WIDTH = 2;
    private static final int HALL_STUB = 4;
    private static final int DOOR_STANDOFF = 3;
    private static final int DOOR_UNGRADED = 3;
    private static final int DETOUR_GAP = 3;
    private static final int PATH_CLEARANCE = 1;
    private static final int PATH_HEADROOM = 3;
    private static final String LAMPPOST = "lamppost";
    private static final int LAMP_FOUNDATION_MAX = 4;
    private static final int LAMP_SCAN_RADIUS = 10;
    private static final int LAMP_MIN_RUN = 8;
    private static final int LAMP_STRIDE = 3;
    private static final int LAMP_MAX_VARIANCE = 2;
    private static final int OVERHANG_MAX = 24;
    private static final int EMBANKMENT_MAX = 16;
    private static final int DRY_FILL_MAX = 3;
    private static final int TERRAIN_PROBE_DEPTH = 64;
    private static final int TREE_LOG_MAX = 4096;
    private static final int LEAF_MAX_DIST = 10;

    private static BlockState placeholderBlock(String type) {
        return switch (type) {
            case "town_hall" -> Blocks.f_50074_.m_49966_();
            case "house" -> Blocks.f_50705_.m_49966_();
            case "farm" -> Blocks.f_50335_.m_49966_();
            case "barracks" -> Blocks.f_50222_.m_49966_();
            case "market" -> Blocks.f_50268_.m_49966_();
            default -> Blocks.f_50076_.m_49966_();
        };
    }

    public static void syncStructures(ServerLevel level, FactionData faction) {
        StructurePlacer.syncStructures(level, faction, false);
    }

    public static void syncStructures(ServerLevel level, FactionData faction, boolean withEffects) {
        boolean dirty;
        StructurePlacer.markOutgrownBuildings(faction);
        boolean bl = dirty = faction.isTerrainFit() ? StructurePlacer.syncTerrainFit(level, faction, withEffects) : StructurePlacer.syncFlatGrid(level, faction, withEffects);
        if (dirty || !withEffects) {
            StructurePlacer.drawPaths(level, faction);
        }
        if (dirty) {
            LivingVillagesSavedData.get(level).m_77762_();
        }
    }

    private static void markOutgrownBuildings(FactionData faction) {
        for (StructureSlot slot : faction.getStructures()) {
            if (!slot.isBuilt() || !slot.isPlaced() || !"mine".equals(slot.getType())) continue;
            int rank = Jobs.levelOf(slot);
            if (slot.getTier() == rank) continue;
            if (slot.getTier() == 0 && rank == 1) {
                slot.setTier(1);
                continue;
            }
            slot.setTier(rank);
            slot.setPlaced(false);
            RecruitsVillages.LOGGER.info("Faction '{}': the mine is being dug out to level {}", (Object)faction.getName(), (Object)rank);
        }
    }

    private static boolean syncFlatGrid(ServerLevel level, FactionData faction, boolean withEffects) {
        BlockPos center = faction.getCenterPos();
        boolean dirty = false;
        ArrayList<StructureSlot> unplaceableHouses = new ArrayList<StructureSlot>();
        if (!faction.isPlotPrepared()) {
            StructurePlacer.flatten(level, center);
            faction.setPlotPrepared(true);
            dirty = true;
        }
        int spacing = (Integer)RecruitsVillagesConfig.STRUCTURE_SPACING.get();
        int nonTownHall = (int)faction.getStructures().stream().filter(s -> !s.getType().equals("town_hall")).count();
        List<int[]> cells = StructurePlacer.gridCells(nonTownHall);
        int gridIndex = 0;
        for (StructureSlot slot : faction.getStructures()) {
            Direction front;
            int z;
            int x;
            boolean isTownHall = slot.getType().equals("town_hall");
            if (isTownHall) {
                x = center.m_123341_();
                z = center.m_123343_();
                front = StructurePlacer.authoredFacing("town_hall");
            } else {
                int[] cell = cells.get(gridIndex++);
                x = center.m_123341_() + cell[0] * spacing;
                z = center.m_123343_() + cell[1] * spacing;
                front = (Boolean)RecruitsVillagesConfig.NATURAL_ORIENTATION.get() != false ? StructurePlacer.facingNearestAxis(cell[0], cell[1]) : StructurePlacer.towardTownHall(cell[0], cell[1]);
            }
            Rotation rotation = StructurePlacer.rotationToFace(StructurePlacer.templateOf(slot), front);
            if (!slot.isBuilt() || slot.isPlaced()) continue;
            slot.setFacing(front.m_122416_());
            if (!StructurePlacer.fundChunks(level, faction, x, z, StructurePlacer.footprintOf(level, slot.getType()))) {
                if (!slot.getType().equals("house")) continue;
                unplaceableHouses.add(slot);
                continue;
            }
            BlockPos pos = new BlockPos(x, center.m_123342_(), z);
            if (slot.hasPlacedPos()) {
                StructurePlacer.clearOldBuilding(level, slot, pos);
            }
            Vec3i size = StructurePlacer.placeStructure(level, pos, StructurePlacer.templateOf(slot), rotation);
            MineShaft.dig(level, faction, slot, pos, size);
            slot.setPlaced(true);
            slot.setPlacedPos(x, center.m_123342_(), z);
            dirty = true;
            if (withEffects) {
                LiveEffects.structureRaised(level, pos, size);
            }
            RecruitsVillages.LOGGER.info("Placed '{}' for faction '{}' at {}", new Object[]{slot.getType(), faction.getName(), pos.m_123344_()});
        }
        if (StructurePlacer.reconcileUnplaceableHouses(faction, unplaceableHouses)) {
            dirty = true;
        }
        return dirty;
    }

    private static boolean syncTerrainFit(ServerLevel level, FactionData faction, boolean withEffects) {
        BlockPos center = faction.getCenterPos();
        boolean dirty = false;
        ArrayList<StructureSlot> unplaceableHouses = new ArrayList<StructureSlot>();
        ArrayList<Placed> occupied = new ArrayList<Placed>();
        for (StructureSlot s : faction.getStructures()) {
            if (!s.hasPlacedPos()) continue;
            occupied.add(new Placed(s.getPlacedX(), s.getPlacedZ(), StructurePlacer.half(StructurePlacer.footprintOf(level, s.getType()))));
        }
        int gap = (Integer)RecruitsVillagesConfig.BUILDING_GAP.get();
        int maxR = (Integer)RecruitsVillagesConfig.VILLAGE_BUILD_RADIUS.get();
        for (StructureSlot slot : faction.getStructures()) {
            int padY;
            int pz;
            int px;
            if (!slot.isBuilt() || slot.isPlaced()) continue;
            Vec3i footprint = StructurePlacer.footprintOf(level, slot.getType());
            int fHalf = StructurePlacer.half(footprint);
            boolean hadPos = slot.hasPlacedPos();
            if (slot.getType().equals("town_hall")) {
                px = center.m_123341_();
                pz = center.m_123343_();
                padY = StructurePlacer.localGroundY(level, px, pz, footprint);
            } else if (hadPos) {
                px = slot.getPlacedX();
                pz = slot.getPlacedZ();
                padY = slot.getPlacedY();
            } else {
                long seed = slot.getId().getMostSignificantBits() ^ slot.getId().getLeastSignificantBits();
                int[] spot = StructurePlacer.searchSpot(level, faction, center, footprint, fHalf, occupied, gap, maxR, seed);
                if (spot == null) {
                    if (slot.getType().equals("house")) {
                        unplaceableHouses.add(slot);
                        continue;
                    }
                    RecruitsVillages.LOGGER.info("Faction '{}': no valid spot yet for a {} within {} blocks; retrying later", new Object[]{faction.getName(), slot.getType(), maxR});
                    continue;
                }
                px = spot[0];
                pz = spot[1];
                padY = StructurePlacer.localGroundY(level, px, pz, footprint);
            }
            if (!StructurePlacer.fundChunks(level, faction, px, pz, footprint)) {
                if (slot.getType().equals("house") && !hadPos) {
                    unplaceableHouses.add(slot);
                    continue;
                }
                if (hadPos) continue;
                slot.setPlacedPos(px, padY, pz);
                occupied.add(new Placed(px, pz, fHalf));
                dirty = true;
                continue;
            }
            StructurePlacer.fitPad(level, px, pz, padY, footprint, occupied);
            Direction front = slot.getType().equals("town_hall") ? StructurePlacer.authoredFacing("town_hall") : ((Boolean)RecruitsVillagesConfig.NATURAL_ORIENTATION.get() != false ? StructurePlacer.facingNearestAxis(px - center.m_123341_(), pz - center.m_123343_()) : StructurePlacer.towardTownHall(px - center.m_123341_(), pz - center.m_123343_()));
            slot.setFacing(front.m_122416_());
            Rotation rotation = StructurePlacer.rotationToFace(StructurePlacer.templateOf(slot), front);
            BlockPos pos = new BlockPos(px, padY, pz);
            if (hadPos) {
                StructurePlacer.clearOldBuilding(level, slot, pos);
            }
            Vec3i size = StructurePlacer.placeStructure(level, pos, StructurePlacer.templateOf(slot), rotation);
            MineShaft.dig(level, faction, slot, pos, size);
            slot.setPlaced(true);
            slot.setPlacedPos(px, padY, pz);
            if (!hadPos) {
                occupied.add(new Placed(px, pz, fHalf));
            }
            dirty = true;
            if (withEffects) {
                LiveEffects.structureRaised(level, pos, size);
            }
            RecruitsVillages.LOGGER.info("Placed '{}' for faction '{}' at {}", new Object[]{slot.getType(), faction.getName(), pos.m_123344_()});
        }
        if (StructurePlacer.reconcileUnplaceableHouses(faction, unplaceableHouses)) {
            dirty = true;
        }
        return dirty;
    }

    private static int half(Vec3i size) {
        return Math.max(size.m_123341_(), size.m_123343_()) / 2;
    }

    @Nullable
    private static int[] searchSpot(ServerLevel level, FactionData faction, BlockPos center, Vec3i footprint, int fHalf, List<Placed> occupied, int gap, int maxR, long seed) {
        Random rng = new Random(seed);
        double angle0 = rng.nextDouble() * Math.PI * 2.0;
        int startR = Math.max(fHalf + 4, 6);
        int arc = Math.max(4, fHalf * 2 + gap);
        for (int r = startR; r <= maxR; r += 4) {
            int steps = Math.max(6, (int)Math.round(Math.PI * 2 * (double)r / (double)arc));
            for (int i = 0; i < steps; ++i) {
                int z;
                double a = angle0 + Math.PI * 2 * (double)i / (double)steps;
                int x = center.m_123341_() + (int)Math.round((double)r * Math.cos(a));
                if (!StructurePlacer.spacedFrom(x, z = center.m_123343_() + (int)Math.round((double)r * Math.sin(a)), fHalf, occupied, gap) || !StructurePlacer.validSpot(level, x, z, footprint) || !RecruitsFactionBridge.spotClaimable(faction, x, z, footprint)) continue;
                return new int[]{x, z};
            }
        }
        return null;
    }

    private static boolean fundChunks(ServerLevel level, FactionData faction, int cx, int cz, Vec3i footprint) {
        List<ChunkPos> needed = RecruitsFactionBridge.unclaimedChunks(faction, cx, cz, footprint);
        if (needed.isEmpty()) {
            return true;
        }
        if (!RecruitsFactionBridge.canClaim(faction, needed)) {
            return false;
        }
        RecruitsFactionBridge.expandClaim(level, faction, needed);
        return true;
    }

    private static boolean reconcileUnplaceableHouses(FactionData faction, List<StructureSlot> unplaceable) {
        if (unplaceable.isEmpty()) {
            return false;
        }
        int refund = 0;
        for (StructureSlot h : unplaceable) {
            if (!h.isConstructionPaid()) continue;
            refund += Economy.structureCost(h.getType()) + h.getLandCost();
        }
        faction.setEmeralds(faction.getEmeralds() + refund);
        faction.getStructures().removeAll(unplaceable);
        int fit = (int)faction.getStructures().stream().filter(s -> s.isBuilt() && s.isPlaced() && s.getType().equals("house")).count();
        faction.setHouseLimit(Math.max(1, fit));
        RecruitsVillages.LOGGER.info("Faction '{}' is out of room for houses; capped at {} (dropped {}, refunded {}e)", new Object[]{faction.getName(), Math.max(1, fit), unplaceable.size(), refund});
        return true;
    }

    private static boolean spacedFrom(int x, int z, int fHalf, List<Placed> occupied, int gap) {
        for (Placed p : occupied) {
            long dz;
            long need = fHalf + p.half() + gap;
            long dx = x - p.x();
            if (dx * dx + (dz = (long)(z - p.z())) * dz >= need * need) continue;
            return false;
        }
        return true;
    }

    private static boolean validSpot(ServerLevel level, int cx, int cz, Vec3i footprint) {
        int hx = footprint.m_123341_() / 2 + 1;
        int hz = footprint.m_123343_() / 2 + 1;
        int[][] pts = new int[][]{{0, 0}, {hx, 0}, {-hx, 0}, {0, hz}, {0, -hz}, {hx, hz}, {hx, -hz}, {-hx, hz}, {-hx, -hz}};
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int[] p : pts) {
            int x = cx + p[0];
            int z = cz + p[1];
            int g = StructurePlacer.terrainGround(level, x, z);
            if (!level.m_6425_(new BlockPos(x, g, z)).m_76178_() || !level.m_6425_(new BlockPos(x, g - 1, z)).m_76178_()) {
                return false;
            }
            min = Math.min(min, g);
            max = Math.max(max, g);
        }
        return max - min <= (Integer)RecruitsVillagesConfig.BUILD_MAX_VARIANCE.get();
    }

    @Nullable
    public static BlockPos positionOf(FactionData faction, StructureSlot target) {
        if (target.hasPlacedPos()) {
            return new BlockPos(target.getPlacedX(), target.getPlacedY(), target.getPlacedZ());
        }
        BlockPos center = faction.getCenterPos();
        int spacing = (Integer)RecruitsVillagesConfig.STRUCTURE_SPACING.get();
        int nonTownHall = (int)faction.getStructures().stream().filter(s -> !s.getType().equals("town_hall")).count();
        List<int[]> cells = StructurePlacer.gridCells(nonTownHall);
        int gridIndex = 0;
        for (StructureSlot slot : faction.getStructures()) {
            if (slot.getType().equals("town_hall")) {
                if (slot != target) continue;
                return center;
            }
            int[] cell = cells.get(gridIndex++);
            if (slot != target) continue;
            return center.m_7918_(cell[0] * spacing, 0, cell[1] * spacing);
        }
        return null;
    }

    public static Vec3 doorstepOf(ServerLevel level, FactionData faction, StructureSlot slot) {
        Entrance door = StructurePlacer.entranceOf(level, faction, slot);
        return SafeSpawn.onGround(level, door.x(), door.z(), door.y());
    }

    public static Entrance entranceOf(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos pos = StructurePlacer.positionOf(faction, slot);
        BlockPos center = faction.getCenterPos();
        if (pos == null) {
            pos = center;
        }
        Direction front = StructurePlacer.frontOf(faction, slot);
        int[] spec = StructurePlacer.entranceSpec(slot.getType());
        Direction side = switch (spec[0]) {
            case 1 -> front.m_122424_();
            case 2 -> front.m_122427_();
            case 3 -> front.m_122428_();
            case 4 -> StructurePlacer.towardTownHall(pos.m_123341_() - center.m_123341_(), pos.m_123343_() - center.m_123343_());
            default -> front;
        };
        Direction along = side.m_122427_();
        int shift = spec[1] + StructurePlacer.facingShift(slot.getType(), side);
        Vec3i size = StructurePlacer.worldFootprint(level, faction, slot);
        int toWall = (side.m_122434_() == Direction.Axis.X ? size.m_123341_() : size.m_123343_()) / 2 + spec[2];
        int x = pos.m_123341_() + side.m_122429_() * toWall + along.m_122429_() * shift;
        int z = pos.m_123343_() + side.m_122431_() * toWall + along.m_122431_() * shift;
        return new Entrance(x, pos.m_123342_(), z, side);
    }

    private static int facingShift(String type, Direction side) {
        Integer scoped = null;
        Integer general = null;
        for (String entry : (List)RecruitsVillagesConfig.ENTRANCE_FACING_SHIFT.get()) {
            int value;
            int eq = entry.indexOf(61);
            if (eq <= 0) continue;
            String key = entry.substring(0, eq).trim();
            int colon = key.indexOf(58);
            String forType = colon > 0 ? key.substring(0, colon).trim() : null;
            Direction dir = Direction.m_122402_((String)key.substring(colon + 1).trim().toLowerCase(Locale.ROOT));
            if (dir != side) continue;
            try {
                value = Integer.parseInt(entry.substring(eq + 1).trim());
            }
            catch (NumberFormatException ex) {
                RecruitsVillages.LOGGER.warn("Bad entranceFacingShift entry '{}' \u2014 expected [type:]direction=blocks", (Object)entry);
                continue;
            }
            if (forType == null) {
                general = value;
                continue;
            }
            if (!forType.equals(type)) continue;
            scoped = value;
        }
        if (scoped != null) {
            return scoped;
        }
        return general != null ? general : 0;
    }

    private static int[] entranceSpec(String type) {
        int reach = (Integer)RecruitsVillagesConfig.PATH_END_OFFSET.get();
        for (String entry : (List)RecruitsVillagesConfig.BUILDING_ENTRANCES.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0 || !entry.substring(0, eq).trim().equals(type)) continue;
            String[] parts = entry.substring(eq + 1).split(",");
            try {
                int out;
                int side = switch (parts[0].trim().toLowerCase(Locale.ROOT)) {
                    case "back" -> 1;
                    case "right" -> 2;
                    case "left" -> 3;
                    case "nearest" -> 4;
                    default -> 0;
                };
                int along = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
                int n = out = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 2;
                if (parts.length > 3) {
                    reach = Integer.parseInt(parts[3].trim());
                }
                return new int[]{side, along, Math.max(2, out), reach};
            }
            catch (NumberFormatException ex) {
                RecruitsVillages.LOGGER.warn("Bad buildingEntrances entry '{}' \u2014 expected type=side,along,out,reach", (Object)entry);
            }
        }
        return new int[]{0, 0, 2, reach};
    }

    private static int entranceReach(String type) {
        return StructurePlacer.entranceSpec(type)[3];
    }

    public static Direction frontOf(FactionData faction, StructureSlot slot) {
        if (slot.hasFacing()) {
            return Direction.m_122407_((int)slot.getFacing());
        }
        if (slot.getType().equals("town_hall")) {
            return StructurePlacer.authoredFacing("town_hall");
        }
        if (faction.isTerrainFit() && ((Boolean)RecruitsVillagesConfig.NATURAL_ORIENTATION.get()).booleanValue()) {
            long seed = slot.getId().getMostSignificantBits() ^ slot.getId().getLeastSignificantBits();
            return Direction.m_122407_((int)new Random(seed).nextInt(4));
        }
        BlockPos pos = StructurePlacer.positionOf(faction, slot);
        BlockPos center = faction.getCenterPos();
        if (pos == null) {
            pos = center;
        }
        return StructurePlacer.towardTownHall(pos.m_123341_() - center.m_123341_(), pos.m_123343_() - center.m_123343_());
    }

    @Nullable
    public static AABB placedBox(ServerLevel level, FactionData faction, StructureSlot slot) {
        if (!slot.hasPlacedPos()) {
            return null;
        }
        BlockPos pos = StructurePlacer.positionOf(faction, slot);
        if (pos == null) {
            return null;
        }
        Vec3i size = StructurePlacer.worldFootprint(level, faction, slot);
        int hx = size.m_123341_() / 2;
        int hz = size.m_123343_() / 2;
        return new AABB((double)(pos.m_123341_() - hx), (double)pos.m_123342_(), (double)(pos.m_123343_() - hz), (double)(pos.m_123341_() - hx + size.m_123341_()), (double)(pos.m_123342_() + size.m_123342_()), (double)(pos.m_123343_() - hz + size.m_123343_()));
    }

    private static Vec3i worldFootprint(ServerLevel level, FactionData faction, StructureSlot slot) {
        Vec3i size = StructurePlacer.footprintOf(level, slot.getType());
        Rotation rot = StructurePlacer.rotationToFace(slot.getType(), StructurePlacer.frontOf(faction, slot));
        boolean quarter = rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90;
        return quarter ? new Vec3i(size.m_123343_(), size.m_123342_(), size.m_123341_()) : size;
    }

    private static void drawPaths(ServerLevel level, FactionData faction) {
        if (!((Boolean)RecruitsVillagesConfig.VILLAGE_PATHS.get()).booleanValue()) {
            return;
        }
        BlockPos center = faction.getCenterPos();
        Vec3i th = StructurePlacer.footprintOf(level, "town_hall");
        int hallReach = StructurePlacer.entranceReach("town_hall");
        int hx = th.m_123341_() / 2 + hallReach;
        int hz = th.m_123343_() / 2 + hallReach;
        Walls none = new Walls(0, 0, -1, -1);
        RoadNode[] gates = new RoadNode[]{new RoadNode(center.m_123341_(), center.m_123343_() - hz, Direction.NORTH, 3, -1, none, hallReach), new RoadNode(center.m_123341_(), center.m_123343_() + hz, Direction.SOUTH, 3, -1, none, hallReach), new RoadNode(center.m_123341_() + hx, center.m_123343_(), Direction.EAST, 3, -1, none, hallReach), new RoadNode(center.m_123341_() - hx, center.m_123343_(), Direction.WEST, 3, -1, none, hallReach)};
        ArrayList<Walls> walls = new ArrayList<Walls>();
        ArrayList<RoadNode> doors = new ArrayList<RoadNode>();
        int hallIndex = -1;
        Walls hallWalls = none;
        for (StructureSlot s : faction.getStructures()) {
            if (!s.isPlaced()) continue;
            Vec3i size = StructurePlacer.worldFootprint(level, faction, s);
            Walls tight = new Walls(s.getPlacedX(), s.getPlacedZ(), size.m_123341_() / 2, size.m_123343_() / 2);
            walls.add(new Walls(tight.x(), tight.z(), tight.hx() + 1, tight.hz() + 1));
            if (s.getType().equals("town_hall")) {
                hallIndex = walls.size() - 1;
                hallWalls = tight;
                continue;
            }
            Entrance door = StructurePlacer.entranceOf(level, faction, s);
            doors.add(new RoadNode(door.x(), door.z(), door.facing(), StructurePlacer.spurWidth(s.getType()), walls.size() - 1, tight, StructurePlacer.entranceReach(s.getType())));
        }
        if (doors.isEmpty()) {
            return;
        }
        Hub[] stubs = new Hub[4];
        boolean[] opened = new boolean[4];
        for (int i = 0; i < 4; ++i) {
            stubs[i] = new Hub(gates[i].x() + gates[i].facing().m_122429_() * 4, gates[i].z() + gates[i].facing().m_122431_() * 4);
        }
        ArrayList<Hub> endings = new ArrayList<Hub>();
        ArrayList remaining = new ArrayList(doors);
        ArrayList<List<Step>> network = new ArrayList<List<Step>>();
        while (!remaining.isEmpty()) {
            RoadNode to = null;
            Hub from = null;
            int gate = -1;
            long best = Long.MAX_VALUE;
            for (RoadNode r : remaining) {
                for (Hub end : endings) {
                    long dist = StructurePlacer.manhattan(end.x(), end.z(), r.x(), r.z());
                    if (dist >= best) continue;
                    best = dist;
                    from = end;
                    to = r;
                    gate = -1;
                }
                for (int i = 0; i < 4; ++i) {
                    long dist;
                    if (opened[i] || (dist = StructurePlacer.manhattan(stubs[i].x(), stubs[i].z(), r.x(), r.z())) >= best) continue;
                    best = dist;
                    from = stubs[i];
                    to = r;
                    gate = i;
                }
            }
            if (to == null || from == null) break;
            if (gate >= 0) {
                ArrayList<Step> trunk = new ArrayList<Step>();
                StructurePlacer.appendRun(trunk, gates[gate].x(), gates[gate].z(), from.x(), from.z(), 3);
                StructurePlacer.paveLine(level, StructurePlacer.openFor(walls, hallIndex, hallWalls, gates[gate].facing().m_122434_() == Direction.Axis.X, hallReach), trunk, trunk.size());
                network.add(trunk);
                endings.add(from);
                opened[gate] = true;
            }
            endings.add(StructurePlacer.drawRoad(level, from, to, walls, network));
            remaining.remove(to);
        }
        StructurePlacer.placeLampPosts(level, faction, network, walls);
    }

    private static void placeLampPosts(ServerLevel level, FactionData faction, List<List<Step>> network, List<Walls> walls) {
        if (!((Boolean)RecruitsVillagesConfig.VILLAGE_LAMP_POSTS.get()).booleanValue()) {
            return;
        }
        int gap = (Integer)RecruitsVillagesConfig.LAMP_BUILDING_GAP.get();
        int spacing = (Integer)RecruitsVillagesConfig.LAMP_SPACING.get();
        Vec3i size = StructurePlacer.footprintOf(level, LAMPPOST);
        int half = Math.max(size.m_123341_(), size.m_123343_()) / 2;
        int offset = 2 + half;
        ArrayList<BlockPos> placed = new ArrayList<BlockPos>();
        for (List<Step> line : network) {
            if (line.size() < 8) continue;
            block1: for (int i = 2; i < line.size() - 2; i += 3) {
                if (!StructurePlacer.isStraightRun(line, i, 2)) continue;
                Step s = line.get(i);
                boolean alongX = StructurePlacer.travelAlongX(line, i);
                for (int dir = -1; dir <= 1; dir += 2) {
                    int lz;
                    int lx = s.x() + (alongX ? 0 : offset * dir);
                    Integer y = StructurePlacer.lampGroundAt(level, lx, lz = s.z() + (alongX ? offset * dir : 0), half, gap, walls, placed, spacing);
                    if (y == null) continue;
                    StructurePlacer.underpinLamp(level, lx, y, lz, half);
                    StructurePlacer.placeStructure(level, new BlockPos(lx, y.intValue(), lz), LAMPPOST, Rotation.NONE);
                    placed.add(new BlockPos(lx, y.intValue(), lz));
                    continue block1;
                }
            }
        }
        if (!placed.isEmpty()) {
            RecruitsVillages.LOGGER.info("Raised {} lamp post(s) along the streets of '{}'", (Object)placed.size(), (Object)faction.getName());
        }
    }

    private static boolean isStraightRun(List<Step> line, int i, int reach) {
        if (i - reach < 0 || i + reach >= line.size()) {
            return false;
        }
        boolean axis = StructurePlacer.travelAlongX(line, i);
        for (int j = i - reach; j <= i + reach; ++j) {
            if (StructurePlacer.travelAlongX(line, j) == axis && !StructurePlacer.isCorner(line, j)) continue;
            return false;
        }
        return true;
    }

    @Nullable
    private static Integer lampGroundAt(ServerLevel level, int x, int z, int half, int gap, List<Walls> walls, List<BlockPos> placed, int spacing) {
        int base;
        for (Walls w : walls) {
            if (Math.abs(x - w.x()) > w.hx() + gap || Math.abs(z - w.z()) > w.hz() + gap) continue;
            return null;
        }
        for (BlockPos p : placed) {
            if (Math.abs(x - p.m_123341_()) >= spacing || Math.abs(z - p.m_123343_()) >= spacing) continue;
            return null;
        }
        int top = base = StructurePlacer.terrainGround(level, x, z);
        for (int dx = -half; dx <= half; ++dx) {
            for (int dz = -half; dz <= half; ++dz) {
                int gy = StructurePlacer.terrainGround(level, x + dx, z + dz);
                if (Math.abs(gy - base) > 2) {
                    return null;
                }
                top = Math.max(top, gy);
                if (!level.m_8055_(new BlockPos(x + dx, gy, z + dz)).m_60819_().m_76178_()) {
                    return null;
                }
                BlockState under = level.m_8055_(new BlockPos(x + dx, gy - 1, z + dz));
                if (!under.m_60819_().m_76178_() || !StructurePlacer.naturalGround(under)) {
                    return null;
                }
                if (!under.m_60713_(Blocks.f_152481_)) continue;
                return null;
            }
        }
        return StructurePlacer.hasLampNear(level, x, base, z, Math.min(spacing, 10), walls) ? null : Integer.valueOf(top);
    }

    private static boolean hasLampNear(ServerLevel level, int x, int y, int z, int radius, List<Walls> walls) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; ++dx) {
            for (int dz = -radius; dz <= radius; ++dz) {
                if (StructurePlacer.blocked(x + dx, z + dz, walls)) continue;
                for (int dy = 0; dy <= 8; ++dy) {
                    m.m_122178_(x + dx, y + dy, z + dz);
                    if (!level.m_8055_((BlockPos)m).m_60713_(Blocks.f_50681_)) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private static void underpinLamp(ServerLevel level, int x, int y, int z, int half) {
        BlockState grass = Blocks.f_50440_.m_49966_();
        BlockState dirt = Blocks.f_50493_.m_49966_();
        for (int dx = -half; dx <= half; ++dx) {
            for (int dz = -half; dz <= half; ++dz) {
                BlockPos p;
                for (int fy = y - 1; fy >= y - 1 - 4 && StructurePlacer.buryable(level.m_8055_(p = new BlockPos(x + dx, fy, z + dz))); --fy) {
                    level.m_7731_(p, fy == y - 1 ? grass : dirt, 34);
                }
            }
        }
    }

    private static long manhattan(int x0, int z0, int x1, int z1) {
        return Math.abs((long)x0 - (long)x1) + Math.abs((long)z0 - (long)z1);
    }

    private static int spurWidth(String type) {
        return type.equals("house") ? 2 : 3;
    }

    private static Hub drawRoad(ServerLevel level, Hub from, RoadNode to, List<Walls> walls, List<List<Step>> network) {
        boolean doorOnX = to.facing().m_122434_() == Direction.Axis.X;
        int out = doorOnX ? to.facing().m_122429_() : to.facing().m_122431_();
        int hubA = doorOnX ? from.x() : from.z();
        int hubB = doorOnX ? from.z() : from.x();
        int doorB = doorOnX ? to.z() : to.x();
        int reach = to.reach();
        int wallA = doorOnX ? to.tight().x() : to.tight().z();
        int wallHalf = doorOnX ? to.tight().hx() : to.tight().hz();
        int endA = wallA + out * (wallHalf + reach);
        int endX = doorOnX ? endA : doorB;
        int endZ = doorOnX ? doorB : endA;
        List<Walls> local = StructurePlacer.openFor(walls, to.wallIndex(), to.tight(), doorOnX, reach);
        int wallB = doorOnX ? to.tight().z() : to.tight().x();
        int wallHalfB = doorOnX ? to.tight().hz() : to.tight().hx();
        int[] sides = new int[]{hubB, wallB - wallHalfB - 3, wallB + wallHalfB + 3};
        int[] joins = new int[]{hubA, endA + out * 3, endA + out * 9, endA + out * 17};
        int roundB = hubB;
        int joinA = endA + out * 3;
        int fewest = Integer.MAX_VALUE;
        block0: for (int side : sides) {
            for (int join : joins) {
                if ((join - endA) * out < 3) continue;
                int crossed = StructurePlacer.routeCrossings(hubA, hubB, side, join, endA, doorB, doorOnX, local);
                if (crossed < fewest) {
                    fewest = crossed;
                    roundB = side;
                    joinA = join;
                }
                if (crossed == 0) break block0;
            }
        }
        int c1x = doorOnX ? hubA : roundB;
        int c1z = doorOnX ? roundB : hubA;
        int c2x = doorOnX ? joinA : roundB;
        int c2z = doorOnX ? roundB : joinA;
        int c3x = doorOnX ? joinA : doorB;
        int c3z = doorOnX ? doorB : joinA;
        ArrayList<Step> line = new ArrayList<Step>();
        StructurePlacer.appendRun(line, from.x(), from.z(), c1x, c1z, 3);
        StructurePlacer.appendRun(line, c1x, c1z, c2x, c2z, 3);
        StructurePlacer.appendRun(line, c2x, c2z, c3x, c3z, 3);
        StructurePlacer.appendRun(line, c3x, c3z, endX, endZ, to.spurWidth());
        StructurePlacer.paveLine(level, local, line, 3);
        network.add(line);
        return new Hub(c3x, c3z);
    }

    private static List<Walls> openFor(List<Walls> walls, int index, Walls tight, boolean onX, int reach) {
        if (index < 0) {
            return walls;
        }
        int shrink = 1 - reach;
        ArrayList<Walls> local = new ArrayList<Walls>(walls);
        local.set(index, onX ? new Walls(tight.x(), tight.z(), tight.hx() - shrink, tight.hz()) : new Walls(tight.x(), tight.z(), tight.hx(), tight.hz() - shrink));
        return local;
    }

    private static int routeCrossings(int hubA, int hubB, int roundB, int joinA, int endA, int doorB, boolean doorOnX, List<Walls> walls) {
        return StructurePlacer.legCrossings(hubB, roundB, hubA, false, doorOnX, walls) + StructurePlacer.legCrossings(hubA, joinA, roundB, true, doorOnX, walls) + StructurePlacer.legCrossings(roundB, doorB, joinA, false, doorOnX, walls) + StructurePlacer.legCrossings(joinA, endA, doorB, true, doorOnX, walls);
    }

    private static int legCrossings(int fromV, int toV, int fixed, boolean alongA, boolean doorOnX, List<Walls> walls) {
        int step = toV >= fromV ? 1 : -1;
        int hits = 0;
        int v = fromV;
        while (true) {
            int a = alongA ? v : fixed;
            int b = alongA ? fixed : v;
            if (StructurePlacer.blocked(doorOnX ? a : b, doorOnX ? b : a, walls)) {
                ++hits;
            }
            if (v == toV) break;
            v += step;
        }
        return hits;
    }

    private static boolean blocked(int x, int z, List<Walls> walls) {
        for (Walls w : walls) {
            if (Math.abs(x - w.x()) > w.hx() || Math.abs(z - w.z()) > w.hz()) continue;
            return true;
        }
        return false;
    }

    private static void appendRun(List<Step> line, int x0, int z0, int x1, int z1, int width) {
        int dx = Integer.signum(x1 - x0);
        int dz = Integer.signum(z1 - z0);
        if (dx != 0 && dz != 0) {
            return;
        }
        int steps = Math.abs(x1 - x0) + Math.abs(z1 - z0);
        for (int i = 0; i <= steps; ++i) {
            Step last;
            int x = x0 + dx * i;
            int z = z0 + dz * i;
            if (i == 0 && !line.isEmpty() && (last = line.get(line.size() - 1)).x() == x && last.z() == z) continue;
            line.add(new Step(x, z, width));
        }
    }

    private static void paveLine(ServerLevel level, List<Walls> walls, List<Step> line, int ungradedTail) {
        int w;
        boolean alongX;
        int dz;
        int dx;
        int hi;
        int lo;
        Step s;
        int i;
        int n = line.size();
        if (n == 0) {
            return;
        }
        int dig = (Integer)RecruitsVillagesConfig.PATH_RAMP_MAX.get();
        int[] y = new int[n];
        boolean[] laid = new boolean[n];
        for (int i2 = 0; i2 < n; ++i2) {
            Step s2 = line.get(i2);
            y[i2] = StructurePlacer.roadGround(level, s2.x(), s2.z());
            laid[i2] = StructurePlacer.isRoadSurface(level, s2.x(), y[i2], s2.z());
        }
        int gradeTo = Math.max(0, n - Math.max(0, ungradedTail));
        StructurePlacer.levelProfile(y, dig, gradeTo, laid);
        StructurePlacer.healDivots(y, laid);
        StructurePlacer.smoothBumps(y, gradeTo);
        HashSet<Long> covered = new HashSet<Long>();
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (i = 0; i < n; ++i) {
            s = line.get(i);
            minY = Math.min(minY, y[i]);
            maxY = Math.max(maxY, y[i]);
            lo = -((s.width() - 1) / 2);
            hi = s.width() / 2;
            if (StructurePlacer.isCorner(line, i)) {
                for (dx = lo; dx <= hi; ++dx) {
                    for (dz = lo; dz <= hi; ++dz) {
                        covered.add(StructurePlacer.col(s.x() + dx, s.z() + dz));
                    }
                }
                continue;
            }
            alongX = StructurePlacer.travelAlongX(line, i);
            for (w = lo; w <= hi; ++w) {
                covered.add(StructurePlacer.col(s.x() + (alongX ? 0 : w), s.z() + (alongX ? w : 0)));
            }
        }
        StructurePlacer.clearTreesOn(level, covered, minY - 4, maxY + 32, StructurePlacer.asProtected(walls));
        for (i = 0; i < n; ++i) {
            s = line.get(i);
            lo = -((s.width() - 1) / 2);
            hi = s.width() / 2;
            if (StructurePlacer.isCorner(line, i)) {
                for (dx = lo; dx <= hi; ++dx) {
                    for (dz = lo; dz <= hi; ++dz) {
                        StructurePlacer.paveAt(level, s.x() + dx, s.z() + dz, y[i], dig, walls);
                    }
                }
                continue;
            }
            alongX = StructurePlacer.travelAlongX(line, i);
            for (w = lo; w <= hi; ++w) {
                StructurePlacer.paveAt(level, s.x() + (alongX ? 0 : w), s.z() + (alongX ? w : 0), y[i], dig, walls);
            }
        }
    }

    private static List<Placed> asProtected(List<Walls> walls) {
        ArrayList<Placed> out = new ArrayList<Placed>(walls.size());
        for (Walls w : walls) {
            out.add(new Placed(w.x(), w.z(), Math.max(w.hx(), w.hz())));
        }
        return out;
    }

    private static void levelProfile(int[] y, int maxCut, int gradeTo, boolean[] laid) {
        int i;
        int[] natural = (int[])y.clone();
        int runMin = Integer.MAX_VALUE;
        for (int h : natural) {
            runMin = Math.min(runMin, h);
        }
        int[] floor = new int[y.length];
        for (i = 0; i < y.length; ++i) {
            floor[i] = (laid[i] ? runMin : natural[i]) - maxCut;
        }
        for (i = 1; i < y.length; ++i) {
            if (i >= gradeTo) continue;
            y[i] = Math.max(floor[i], Math.min(y[i], y[i - 1] + 1));
        }
        for (i = y.length - 2; i >= 0; --i) {
            if (i >= gradeTo) continue;
            y[i] = Math.max(floor[i], Math.min(y[i], y[i + 1] + 1));
        }
    }

    private static void smoothBumps(int[] y, int gradeTo) {
        for (int pass = 0; pass < 2; ++pass) {
            boolean changed = false;
            for (int i = 1; i < y.length - 1 && i < gradeTo; ++i) {
                if (y[i - 1] != y[i + 1] || Math.abs(y[i] - y[i - 1]) != 1) continue;
                y[i] = y[i - 1];
                changed = true;
            }
            if (!changed) break;
        }
    }

    private static boolean isRoadSurface(ServerLevel level, int x, int y, int z) {
        return level.m_8055_(new BlockPos(x, y - 1, z)).m_60713_(Blocks.f_152481_);
    }

    private static void healDivots(int[] y, boolean[] laid) {
        int[] floor = (int[])y.clone();
        for (int pass = 0; pass < 3; ++pass) {
            boolean changed = false;
            for (int i = 1; i < y.length - 1; ++i) {
                int lift;
                if (!laid[i] || !laid[i - 1] || !laid[i + 1] || (lift = Math.min(Math.min(y[i - 1], y[i + 1]) - 1, floor[i] + 3)) <= y[i]) continue;
                y[i] = lift;
                changed = true;
            }
            if (!changed) break;
        }
    }

    private static boolean isCorner(List<Step> line, int i) {
        if (i == 0 || i == line.size() - 1) {
            return false;
        }
        return StructurePlacer.travelAlongX(line, i - 1) != StructurePlacer.travelAlongX(line, i + 1);
    }

    private static boolean travelAlongX(List<Step> line, int i) {
        Step other;
        Step here = line.get(i);
        Step step = other = i + 1 < line.size() ? line.get(i + 1) : line.get(Math.max(0, i - 1));
        if (other.x() != here.x()) {
            return true;
        }
        if (other.z() != here.z()) {
            return false;
        }
        return i > 0 && line.get(i - 1).x() != here.x();
    }

    private static int roadGround(ServerLevel level, int x, int z) {
        int top;
        int y = top = StructurePlacer.terrainGround(level, x, z);
        boolean found = false;
        for (int i = 0; i < 24 && y - 1 > level.m_141937_(); ++i) {
            BlockState st = level.m_8055_(new BlockPos(x, y - 1, z));
            if (!st.m_60819_().m_76178_() || StructurePlacer.naturalGround(st)) {
                found = true;
                break;
            }
            --y;
        }
        if (!found) {
            y = top;
        }
        if (!level.m_8055_(new BlockPos(x, y, z)).m_60819_().m_76178_()) {
            return level.m_6924_(Heightmap.Types.WORLD_SURFACE, x, z);
        }
        return y;
    }

    private static boolean naturalGround(BlockState st) {
        return st.m_204336_(BlockTags.f_144274_) || st.m_204336_(BlockTags.f_13029_) || st.m_204336_(BlockTags.f_13061_) || st.m_204336_(BlockTags.f_198156_) || st.m_60713_(Blocks.f_49994_) || st.m_60713_(Blocks.f_50129_) || st.m_60713_(Blocks.f_50127_) || st.m_60713_(Blocks.f_152481_) || st.m_60713_(Blocks.f_50093_);
    }

    private static void paveAt(ServerLevel level, int x, int z, int y, int dig, List<Walls> walls) {
        BlockPos p;
        if (StructurePlacer.blocked(x, z, walls)) {
            return;
        }
        if (y - 1 <= level.m_141937_() || y >= level.m_151558_()) {
            return;
        }
        int clear = 0;
        for (int hy = y; hy < y + 3 + dig && hy < level.m_151558_(); ++hy) {
            BlockPos p2 = new BlockPos(x, hy, z);
            BlockState st = level.m_8055_(p2);
            if (st.m_60795_()) {
                if (++clear < 3) continue;
                break;
            }
            clear = 0;
            if (st.m_204336_(BlockTags.f_13106_) || st.m_204336_(BlockTags.f_13035_)) continue;
            if (!StructurePlacer.naturalGround(st) && !st.m_247087_()) break;
            level.m_7731_(p2, Blocks.f_50016_.m_49966_(), 34);
        }
        boolean bridging = !level.m_8055_(new BlockPos(x, y - 1, z)).m_60819_().m_76178_();
        int fillMax = bridging ? 16 : 3;
        for (int fy = y - 1; fy >= y - 1 - fillMax && StructurePlacer.buryable(level.m_8055_(p = new BlockPos(x, fy, z))); --fy) {
            level.m_7731_(p, Blocks.f_50493_.m_49966_(), 34);
        }
        level.m_7731_(new BlockPos(x, y - 1, z), Blocks.f_152481_.m_49966_(), 34);
    }

    public static String templateOf(StructureSlot slot) {
        List upgraded;
        if (slot.getType().equals("mine")) {
            List levels = (List)RecruitsVillagesConfig.MINE_VARIANTS.get();
            if (levels.isEmpty()) {
                return slot.getType();
            }
            int rank = Math.max(1, Math.min(levels.size(), Jobs.levelOf(slot)));
            return (String)levels.get(rank - 1);
        }
        if (!slot.getType().equals("house")) {
            return slot.getType();
        }
        List variants = (List)RecruitsVillagesConfig.HOUSE_VARIANTS.get();
        if (variants.isEmpty()) {
            return slot.getType();
        }
        if (!slot.hasVariant()) {
            slot.setVariant(new Random(slot.getId().getMostSignificantBits()).nextInt(variants.size()));
        }
        int design = Math.floorMod(slot.getVariant(), variants.size());
        if (slot.getTier() > 0 && design < (upgraded = (List)RecruitsVillagesConfig.HOUSE_UPGRADE_VARIANTS.get()).size()) {
            return (String)upgraded.get(design);
        }
        return (String)variants.get(design);
    }

    public static Vec3i footprintOf(ServerLevel level, String type) {
        return level.m_215082_().m_230407_(new ResourceLocation("recruitsvillages", type)).map(StructureTemplate::m_163801_).orElse(PLACEHOLDER_SIZE);
    }

    private static int localGroundY(ServerLevel level, int x, int z, Vec3i size) {
        int hx = Math.max(1, size.m_123341_() / 2);
        int hz = Math.max(1, size.m_123343_() / 2);
        int[] h = new int[]{StructurePlacer.ground(level, x, z), StructurePlacer.ground(level, x - hx, z - hz), StructurePlacer.ground(level, x + hx, z - hz), StructurePlacer.ground(level, x - hx, z + hz), StructurePlacer.ground(level, x + hx, z + hz)};
        Arrays.sort(h);
        return h[h.length / 2];
    }

    private static int ground(ServerLevel level, int x, int z) {
        return StructurePlacer.terrainGround(level, x, z);
    }

    public static int terrainGround(ServerLevel level, int x, int z) {
        int y = level.m_6924_(Heightmap.Types.OCEAN_FLOOR, x, z);
        int floor = level.m_141937_() + 1;
        for (int i = 0; i < 64 && y > floor; --y, ++i) {
            if (!StructurePlacer.naturalGround(level.m_8055_(new BlockPos(x, y - 1, z)))) continue;
            return y;
        }
        return level.m_6924_(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    private static void fitPad(ServerLevel level, int cx, int cz, int padY, Vec3i size, List<Placed> placed) {
        int apron = 2;
        int hx = size.m_123341_() / 2 + apron;
        int hz = size.m_123343_() / 2 + apron;
        int clear = (Integer)RecruitsVillagesConfig.PLOT_CLEAR_HEIGHT.get();
        int maxFoundation = 16;
        BlockState grass = Blocks.f_50440_.m_49966_();
        BlockState dirt = Blocks.f_50493_.m_49966_();
        BlockState air = Blocks.f_50016_.m_49966_();
        StructurePlacer.clearTrees(level, cx, cz, padY, size, placed);
        for (int dx = -hx; dx <= hx; ++dx) {
            for (int dz = -hz; dz <= hz; ++dz) {
                BlockPos p;
                int y;
                int x = cx + dx;
                int z = cz + dz;
                level.m_7731_(new BlockPos(x, padY - 1, z), grass, 34);
                for (y = padY - 2; y >= padY - 1 - maxFoundation && StructurePlacer.buryable(level.m_8055_(p = new BlockPos(x, y, z))); --y) {
                    level.m_7731_(p, dirt, 34);
                }
                for (y = padY; y < padY + clear; ++y) {
                    p = new BlockPos(x, y, z);
                    if (level.m_8055_(p).m_60795_()) continue;
                    level.m_7731_(p, air, 34);
                }
            }
        }
        StructurePlacer.skirtPad(level, cx, cz, padY, size, placed);
    }

    private static void skirtPad(ServerLevel level, int cx, int cz, int padY, Vec3i size, List<Placed> placed) {
        int rampMax = (Integer)RecruitsVillagesConfig.TERRAIN_RAMP_MAX.get();
        if (rampMax <= 0) {
            return;
        }
        int apron = 2;
        int hx = size.m_123341_() / 2 + apron;
        int hz = size.m_123343_() / 2 + apron;
        int clear = (Integer)RecruitsVillagesConfig.PLOT_CLEAR_HEIGHT.get();
        int maxFoundation = 16;
        BlockState grass = Blocks.f_50440_.m_49966_();
        BlockState dirt = Blocks.f_50493_.m_49966_();
        BlockState air = Blocks.f_50016_.m_49966_();
        for (int dx = -(hx + rampMax); dx <= hx + rampMax; ++dx) {
            for (int dz = -(hz + rampMax); dz <= hz + rampMax; ++dz) {
                BlockPos p;
                int y;
                int naturalAir;
                int ringAirY;
                int z;
                int x;
                int outset = Math.max(Math.abs(dx) - hx, Math.abs(dz) - hz);
                if (outset <= 0 || outset > rampMax || StructurePlacer.inPlaced(x = cx + dx, z = cz + dz, placed) || (ringAirY = padY - outset) <= (naturalAir = StructurePlacer.terrainGround(level, x, z))) continue;
                level.m_7731_(new BlockPos(x, ringAirY - 1, z), grass, 34);
                for (y = ringAirY - 2; y >= ringAirY - 1 - maxFoundation && StructurePlacer.buryable(level.m_8055_(p = new BlockPos(x, y, z))); --y) {
                    level.m_7731_(p, dirt, 34);
                }
                for (y = ringAirY; y < padY + clear; ++y) {
                    p = new BlockPos(x, y, z);
                    if (level.m_8055_(p).m_60795_()) continue;
                    level.m_7731_(p, air, 34);
                }
            }
        }
    }

    private static void clearTrees(ServerLevel level, int cx, int cz, int padY, Vec3i size, List<Placed> placed) {
        int dz;
        int dx;
        int apron = 2;
        int hx = size.m_123341_() / 2 + apron;
        int hz = size.m_123343_() / 2 + apron;
        int rampMax = (Integer)RecruitsVillagesConfig.TERRAIN_RAMP_MAX.get();
        HashSet<Long> graded = new HashSet<Long>();
        for (dx = -hx; dx <= hx; ++dx) {
            for (dz = -hz; dz <= hz; ++dz) {
                graded.add(StructurePlacer.col(cx + dx, cz + dz));
            }
        }
        if (rampMax > 0) {
            for (dx = -(hx + rampMax); dx <= hx + rampMax; ++dx) {
                for (dz = -(hz + rampMax); dz <= hz + rampMax; ++dz) {
                    int z;
                    int x;
                    int outset = Math.max(Math.abs(dx) - hx, Math.abs(dz) - hz);
                    if (outset <= 0 || outset > rampMax || padY - outset <= StructurePlacer.terrainGround(level, x = cx + dx, z = cz + dz)) continue;
                    graded.add(StructurePlacer.col(x, z));
                }
            }
        }
        StructurePlacer.clearTreesOn(level, graded, padY - 4, padY + 32, placed);
    }

    private static void clearTreesOn(ServerLevel level, Set<Long> columns, int yLow, int yTop, List<Placed> placed) {
        HashSet<BlockPos> removed = new HashSet<BlockPos>();
        for (long c : columns) {
            int z;
            int x = StructurePlacer.colX(c);
            if (StructurePlacer.inPlaced(x, z = StructurePlacer.colZ(c), placed)) continue;
            for (int y = yLow; y <= yTop; ++y) {
                BlockPos trunkLog;
                BlockPos p = new BlockPos(x, y, z);
                BlockState st = level.m_8055_(p);
                if (st.m_204336_(BlockTags.f_13106_)) {
                    if (removed.contains(p)) continue;
                    StructurePlacer.collectTrunk(level, p, removed, placed);
                    continue;
                }
                if (!st.m_204336_(BlockTags.f_13035_) || (trunkLog = StructurePlacer.trunkOfLeaf(level, p, placed)) == null || removed.contains(trunkLog)) continue;
                StructurePlacer.collectTrunk(level, trunkLog, removed, placed);
            }
        }
        if (removed.isEmpty()) {
            return;
        }
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos p : removed) {
            minX = Math.min(minX, p.m_123341_());
            maxX = Math.max(maxX, p.m_123341_());
            minZ = Math.min(minZ, p.m_123343_());
            maxZ = Math.max(maxZ, p.m_123343_());
        }
        int ex = 20;
        ArrayList<BlockPos> allLogs = new ArrayList<BlockPos>();
        for (int x = minX - ex; x <= maxX + ex; ++x) {
            for (int z = minZ - ex; z <= maxZ + ex; ++z) {
                if (StructurePlacer.inPlaced(x, z, placed)) continue;
                for (int y = yLow; y <= yTop; ++y) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!level.m_8055_(p).m_204336_(BlockTags.f_13106_)) continue;
                    allLogs.add(p);
                }
            }
        }
        StructurePlacer.clearOwnedLeaves(level, allLogs, removed, placed);
        BlockState air = Blocks.f_50016_.m_49966_();
        for (BlockPos p : removed) {
            level.m_7731_(p, air, 34);
        }
    }

    private static void collectTrunk(ServerLevel level, BlockPos start, Set<BlockPos> logs, List<Placed> placed) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        while (!queue.isEmpty() && logs.size() < 4096) {
            BlockPos p = (BlockPos)queue.poll();
            if (logs.contains(p) || StructurePlacer.inPlaced(p.m_123341_(), p.m_123343_(), placed) || !level.m_8055_(p).m_204336_(BlockTags.f_13106_)) continue;
            logs.add(p);
            for (BlockPos n : StructurePlacer.neighbours26(p)) {
                queue.add(n);
            }
        }
    }

    @Nullable
    private static BlockPos trunkOfLeaf(ServerLevel level, BlockPos leaf, List<Placed> placed) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<BlockPos>();
        HashSet<BlockPos> seen = new HashSet<BlockPos>();
        queue.add(leaf);
        seen.add(leaf);
        while (!queue.isEmpty()) {
            BlockPos p = (BlockPos)queue.poll();
            for (BlockPos n : StructurePlacer.neighbours26(p)) {
                if (StructurePlacer.chebyshev(n, leaf) > 10 || !seen.add(n) || StructurePlacer.inPlaced(n.m_123341_(), n.m_123343_(), placed)) continue;
                BlockState st = level.m_8055_(n);
                if (st.m_204336_(BlockTags.f_13106_)) {
                    return n;
                }
                if (!st.m_204336_(BlockTags.f_13035_)) continue;
                queue.add(n);
            }
        }
        return null;
    }

    private static void clearOwnedLeaves(ServerLevel level, List<BlockPos> allLogs, Set<BlockPos> removed, List<Placed> placed) {
        HashMap<BlockPos, Boolean> ownedByRemoved = new HashMap<BlockPos, Boolean>();
        HashMap<BlockPos, Integer> depth = new HashMap<BlockPos, Integer>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<BlockPos>();
        for (boolean removedPass : new boolean[]{false, true}) {
            for (BlockPos log : allLogs) {
                if (removed.contains(log) != removedPass) continue;
                for (BlockPos n : StructurePlacer.neighbours26(log)) {
                    if (!level.m_8055_(n).m_204336_(BlockTags.f_13035_) || ownedByRemoved.putIfAbsent(n, removedPass) != null) continue;
                    depth.put(n, 1);
                    queue.add(n);
                }
            }
        }
        while (!queue.isEmpty()) {
            BlockPos p = (BlockPos)queue.poll();
            int d = (Integer)depth.get(p);
            if (d >= 10) continue;
            boolean rem = (Boolean)ownedByRemoved.get(p);
            for (BlockPos n : StructurePlacer.neighbours26(p)) {
                if (ownedByRemoved.containsKey(n) || !level.m_8055_(n).m_204336_(BlockTags.f_13035_)) continue;
                ownedByRemoved.put(n, rem);
                depth.put(n, d + 1);
                queue.add(n);
            }
        }
        BlockState air = Blocks.f_50016_.m_49966_();
        for (Map.Entry e : ownedByRemoved.entrySet()) {
            if (!((Boolean)e.getValue()).booleanValue() || StructurePlacer.inPlaced(((BlockPos)e.getKey()).m_123341_(), ((BlockPos)e.getKey()).m_123343_(), placed)) continue;
            level.m_7731_((BlockPos)e.getKey(), air, 34);
        }
    }

    private static boolean inPlaced(int x, int z, List<Placed> placed) {
        for (Placed p : placed) {
            if (Math.abs(x - p.x()) > p.half() || Math.abs(z - p.z()) > p.half()) continue;
            return true;
        }
        return false;
    }

    private static long col(int x, int z) {
        return (long)x & 0xFFFFFFFFL | (long)z << 32;
    }

    private static int colX(long c) {
        return (int)(c & 0xFFFFFFFFL);
    }

    private static int colZ(long c) {
        return (int)(c >> 32);
    }

    private static List<BlockPos> neighbours26(BlockPos p) {
        ArrayList<BlockPos> out = new ArrayList<BlockPos>(26);
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dy = -1; dy <= 1; ++dy) {
                for (int dz = -1; dz <= 1; ++dz) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    out.add(p.m_7918_(dx, dy, dz));
                }
            }
        }
        return out;
    }

    private static int chebyshev(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.m_123341_() - b.m_123341_()), Math.max(Math.abs(a.m_123342_() - b.m_123342_()), Math.abs(a.m_123343_() - b.m_123343_())));
    }

    private static boolean buryable(BlockState state) {
        if (state.m_60795_() || !state.m_60819_().m_76178_() || state.m_247087_()) {
            return true;
        }
        return state.m_60713_(Blocks.f_50440_) || state.m_60713_(Blocks.f_50599_) || state.m_60713_(Blocks.f_50195_) || state.m_60713_(Blocks.f_152481_) || state.m_60713_(Blocks.f_50125_) || state.m_60713_(Blocks.f_50127_);
    }

    private static void flatten(ServerLevel level, BlockPos center) {
        int r = (Integer)RecruitsVillagesConfig.PLOT_FLATTEN_RADIUS.get();
        int clear = (Integer)RecruitsVillagesConfig.PLOT_CLEAR_HEIGHT.get();
        BlockState floor = Blocks.f_50440_.m_49966_();
        BlockState air = Blocks.f_50016_.m_49966_();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dz = -r; dz <= r; ++dz) {
                level.m_7731_(center.m_7918_(dx, -1, dz), floor, 34);
                for (int dy = 0; dy < clear; ++dy) {
                    level.m_7731_(center.m_7918_(dx, dy, dz), air, 34);
                }
            }
        }
    }

    private static void clearOldBuilding(ServerLevel level, StructureSlot slot, BlockPos center) {
        Vec3i box = StructurePlacer.largestDesign(level, slot);
        int half = Math.max(box.m_123341_(), box.m_123343_()) / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = box.m_123342_(); dy >= 0; --dy) {
            for (int dx = -half; dx <= half; ++dx) {
                for (int dz = -half; dz <= half; ++dz) {
                    m.m_122178_(center.m_123341_() + dx, center.m_123342_() + dy, center.m_123343_() + dz);
                    if (level.m_8055_((BlockPos)m).m_60795_()) continue;
                    level.m_7731_((BlockPos)m, Blocks.f_50016_.m_49966_(), 34);
                }
            }
        }
    }

    private static Vec3i largestDesign(ServerLevel level, StructureSlot slot) {
        ArrayList<String> designs = new ArrayList<String>();
        designs.add(StructurePlacer.templateOf(slot));
        if (slot.getType().equals("house")) {
            for (String s : (List)RecruitsVillagesConfig.HOUSE_VARIANTS.get()) {
                designs.add(s);
            }
            for (String s : (List)RecruitsVillagesConfig.HOUSE_UPGRADE_VARIANTS.get()) {
                designs.add(s);
            }
        } else if ("mine".equals(slot.getType())) {
            for (String s : (List)RecruitsVillagesConfig.MINE_VARIANTS.get()) {
                designs.add(s);
            }
        }
        int x = 0;
        int y = 0;
        int z = 0;
        for (String design : designs) {
            Vec3i size = StructurePlacer.footprintOf(level, design);
            x = Math.max(x, size.m_123341_());
            y = Math.max(y, size.m_123342_());
            z = Math.max(z, size.m_123343_());
        }
        return new Vec3i(x, y, z);
    }

    private static Vec3i placeStructure(ServerLevel level, BlockPos cellCenter, String type, Rotation rotation) {
        ResourceLocation id = new ResourceLocation("recruitsvillages", type);
        Optional template = level.m_215082_().m_230407_(id);
        if (template.isPresent()) {
            StructureTemplate tmpl = (StructureTemplate)template.get();
            Vec3i size = tmpl.m_163801_();
            BlockPos pivot = new BlockPos(size.m_123341_() / 2, 0, size.m_123343_() / 2);
            BlockPos corner = cellCenter.m_7918_(-size.m_123341_() / 2, 0, -size.m_123343_() / 2);
            StructurePlaceSettings settings = new StructurePlaceSettings().m_74379_(rotation).m_74377_(Mirror.NONE).m_74385_(pivot).m_74392_(false);
            tmpl.m_230328_((ServerLevelAccessor)level, corner, corner, settings, level.m_213780_(), 34);
            Beds.clearIn(level, new AABB((double)corner.m_123341_(), (double)corner.m_123342_(), (double)corner.m_123343_(), (double)(corner.m_123341_() + size.m_123341_()), (double)(corner.m_123342_() + size.m_123342_()), (double)(corner.m_123343_() + size.m_123343_())));
            return size;
        }
        StructurePlacer.placePlaceholder(level, cellCenter, type);
        return PLACEHOLDER_SIZE;
    }

    private static Direction facingNearestAxis(int dx, int dz) {
        if (Math.abs(dx) >= Math.abs(dz)) {
            if (dz > 0) {
                return Direction.NORTH;
            }
            if (dz < 0) {
                return Direction.SOUTH;
            }
            return dx >= 0 ? Direction.WEST : Direction.EAST;
        }
        if (dx > 0) {
            return Direction.WEST;
        }
        if (dx < 0) {
            return Direction.EAST;
        }
        return dz >= 0 ? Direction.NORTH : Direction.SOUTH;
    }

    private static Rotation rotationToFace(String type, Direction want) {
        Direction authored = StructurePlacer.authoredFacing(type);
        for (Rotation r : Rotation.values()) {
            if (r.m_55954_(authored) != want) continue;
            return r;
        }
        return Rotation.NONE;
    }

    private static Direction towardTownHall(int dx, int dz) {
        if (dx < 0) {
            return Direction.EAST;
        }
        if (dx > 0) {
            return Direction.WEST;
        }
        if (dz < 0) {
            return Direction.SOUTH;
        }
        return Direction.NORTH;
    }

    private static Direction authoredFacing(String type) {
        for (String entry : (List)RecruitsVillagesConfig.TEMPLATE_FACING.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0 || !entry.substring(0, eq).trim().equals(type)) continue;
            Direction dir = Direction.m_122402_((String)entry.substring(eq + 1).trim().toLowerCase(Locale.ROOT));
            if (dir != null && dir.m_122434_().m_122479_()) {
                return dir;
            }
            RecruitsVillages.LOGGER.warn("Bad templateFacing entry '{}' \u2014 expected north/south/east/west", (Object)entry);
        }
        return Direction.NORTH;
    }

    private static void placePlaceholder(ServerLevel level, BlockPos cellCenter, String type) {
        BlockState block = StructurePlacer.placeholderBlock(type);
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                level.m_7731_(cellCenter.m_7918_(dx, 0, dz), block, 34);
            }
        }
        for (int dy = 1; dy <= 3; ++dy) {
            level.m_7731_(cellCenter.m_7918_(0, dy, 0), block, 34);
        }
    }

    private static List<int[]> gridCells(int atLeast) {
        ArrayList<int[]> cells = new ArrayList<int[]>();
        int r = 1;
        while (cells.size() < Math.max(1, atLeast)) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    cells.add(new int[]{dx, dz});
                }
            }
            ++r;
        }
        return cells;
    }

    private StructurePlacer() {
    }

    private record Placed(int x, int z, int half) {
    }

    public record Entrance(int x, int y, int z, Direction facing) {
    }

    private record Walls(int x, int z, int hx, int hz) {
    }

    private record RoadNode(int x, int z, Direction facing, int spurWidth, int wallIndex, Walls tight, int reach) {
    }

    private record Hub(int x, int z) {
    }

    private record Step(int x, int z, int width) {
    }
}

