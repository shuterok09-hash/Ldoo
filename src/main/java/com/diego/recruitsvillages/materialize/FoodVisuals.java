/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;




import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.UUIDUtil;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.sim.FoodJobs;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;

public final class FoodVisuals {
    private static final int DELAY_TICKS = 60;
    private static final int PADDOCK_ANIMALS = 3;
    private static final int PATCH_RADIUS = 4;
    private static final int FLAGS = 34;
    private static final Predicate<BlockState> FIELD_CENTRE = s -> s.is(Blocks.STONE_BRICK_WALL) && s.hasProperty((Property)BlockStateProperties.WATERLOGGED) && s.getValue(BlockStateProperties.WATERLOGGED) != false;
    private static final Predicate<BlockState> PADDOCK_PAD = s -> s.is(Blocks.COARSE_DIRT);
    private static final Predicate<BlockState> SMOKER = s -> s.is(Blocks.SMOKER);
    private static final String PADDOCK_FACTION_TAG = "RVPaddockFaction";
    private static final String PADDOCK_SLOT_TAG = "RVPaddockSlot";

    @Nullable
    public static BlockPos smokerOf(ServerLevel level, FactionData faction, StructureSlot slot) {
        return FoodVisuals.findBlock(level, faction, slot, SMOKER);
    }

    public static void tendFarms(ServerLevel level, FactionData faction) {
        if (!FoodVisuals.active(faction)) {
            return;
        }
        for (StructureSlot slot : faction.getStructures()) {
            BlockPos centre;
            if (!FoodVisuals.isBuiltWorker(slot, "farm") || (centre = FoodVisuals.findBlock(level, faction, slot, FIELD_CENTRE)) == null) continue;
            FoodVisuals.tendField(level, centre, false);
        }
    }

    public static void harvest(ServerLevel level, FactionData faction, StructureSlot slot, int workerLevel) {
        if (!FoodVisuals.active(faction)) {
            return;
        }
        if (slot.getType().equals("farm")) {
            FoodVisuals.harvestFarm(level, faction, slot);
        } else if (slot.getType().equals("butcher")) {
            FoodVisuals.harvestButcher(level, faction, slot, workerLevel);
        }
    }

    public static void stockPaddocks(ServerLevel level, FactionData faction) {
        if (!FoodVisuals.active(faction)) {
            return;
        }
        for (StructureSlot slot : faction.getStructures()) {
            List<BlockPos> pens;
            if (!FoodVisuals.isBuiltWorker(slot, "butcher") || (pens = FoodVisuals.findBlocks(level, faction, slot, PADDOCK_PAD)).isEmpty()) continue;
            FoodVisuals.ensurePaddock(level, faction, slot, pens, FoodVisuals.animalType(FoodJobs.levelFor(slot.getWorkerXp())));
        }
    }

    private static void harvestFarm(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos centre = FoodVisuals.findBlock(level, faction, slot, FIELD_CENTRE);
        if (centre == null) {
            return;
        }
        FoodVisuals.tendField(level, centre, true);
        FoodVisuals.cutField(level, centre);
        LiveEffects.queueTask(60, () -> FoodVisuals.replantField(level, centre));
    }

    private static void tendField(ServerLevel level, BlockPos centre, boolean ripen) {
        CropBlock wheat = (CropBlock)Blocks.WHEAT;
        for (BlockPos soil : FoodVisuals.fieldSoil(level, centre)) {
            BlockState grown;
            BlockState cropState;
            BlockPos crop = soil.above();
            if (level.getBlockState(soil).is(Blocks.DIRT)) {
                level.setBlock(soil, (BlockState)Blocks.FARMLAND.defaultBlockState().setValue((Property)FarmlandBlock.MOISTURE, (Comparable)Integer.valueOf(7)), 34);
                level.setBlock(crop, Blocks.WHEAT.defaultBlockState(), 34);
            } else if (level.getBlockState(soil).is(Blocks.FARMLAND) && !level.getBlockState(crop).is(Blocks.WHEAT)) {
                level.setBlock(crop, Blocks.WHEAT.defaultBlockState(), 34);
            }
            if (!(cropState = level.getBlockState(crop)).is(Blocks.WHEAT)) continue;
            if (!wheat.isMaxAge(cropState)) {
                wheat.performBonemeal(level, level.getRandom(), crop, cropState);
                level.levelEvent(1505, crop, 0);
            }
            if (!ripen || !(grown = level.getBlockState(crop)).is(Blocks.WHEAT) || wheat.isMaxAge(grown)) continue;
            level.setBlock(crop, (BlockState)grown.setValue((Property)CropBlock.AGE, (Comparable)Integer.valueOf(7)), 34);
        }
    }

    private static void cutField(ServerLevel level, BlockPos centre) {
        SoundType sound = Blocks.WHEAT.defaultBlockState().getSoundType();
        int idx = 0;
        for (BlockPos soil : FoodVisuals.fieldSoil(level, centre)) {
            BlockPos crop = soil.above();
            BlockState cs = level.getBlockState(crop);
            if (!cs.is(Blocks.WHEAT)) continue;
            level.sendParticles((ParticleOptions)new BlockParticleOption(ParticleTypes.BLOCK, cs), (double)crop.getX() + 0.5, (double)crop.getY() + 0.3, (double)crop.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.0);
            level.setBlock(crop, Blocks.AIR.defaultBlockState(), 34);
            if (idx % 9 == 0) {
                level.playSound(null, crop, sound.getBreakSound(), SoundSource.BLOCKS, 0.7f, sound.getPitch());
            }
            ++idx;
        }
    }

    private static void replantField(ServerLevel level, BlockPos centre) {
        if (!level.isLoaded(centre)) {
            return;
        }
        SoundType sound = Blocks.WHEAT.defaultBlockState().getSoundType();
        int idx = 0;
        for (BlockPos soil : FoodVisuals.fieldSoil(level, centre)) {
            if (!level.getBlockState(soil).is(Blocks.FARMLAND)) {
                level.setBlock(soil, (BlockState)Blocks.FARMLAND.defaultBlockState().setValue((Property)FarmlandBlock.MOISTURE, (Comparable)Integer.valueOf(7)), 34);
            }
            BlockPos crop = soil.above();
            level.setBlock(crop, Blocks.WHEAT.defaultBlockState(), 34);
            if (idx % 9 == 0) {
                level.playSound(null, crop, sound.getPlaceSound(), SoundSource.BLOCKS, 0.7f, sound.getPitch());
            }
            ++idx;
        }
    }

    private static List<BlockPos> fieldSoil(ServerLevel level, BlockPos centre) {
        int soilY = FoodVisuals.soilLayer(level, centre);
        ArrayList<BlockPos> cells = new ArrayList<BlockPos>(80);
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                if (dx == 0 && dz == 0) continue;
                cells.add(new BlockPos(centre.getX() + dx, soilY, centre.getZ() + dz));
            }
        }
        return cells;
    }

    private static int soilLayer(ServerLevel level, BlockPos centre) {
        int[][] ring = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int y : new int[]{centre.getY(), centre.getY() - 1}) {
            for (int[] d : ring) {
                BlockState s = level.getBlockState(new BlockPos(centre.getX() + d[0], y, centre.getZ() + d[1]));
                if (!s.is(Blocks.FARMLAND) && !s.is(Blocks.DIRT)) continue;
                return y;
            }
        }
        return centre.getY();
    }

    private static void harvestButcher(ServerLevel level, FactionData faction, StructureSlot slot, int workerLevel) {
        List<BlockPos> pens = FoodVisuals.findBlocks(level, faction, slot, PADDOCK_PAD);
        if (pens.isEmpty()) {
            return;
        }
        EntityType<?> type = FoodVisuals.animalType(workerLevel);
        FoodVisuals.ensurePaddock(level, faction, slot, pens, type);
        FoodVisuals.slayOne(level, pens, type);
        LiveEffects.queueTask(60, () -> {
            if (level.isLoaded((BlockPos)pens.get(0))) {
                FoodVisuals.ensurePaddock(level, faction, slot, pens, type);
            }
        });
    }

    private static EntityType<?> entityType(String id) {
        return BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(id)).map(reference -> reference.value()).orElseThrow();
    }

    private static EntityType<?> animalType(int workerLevel) {
        return workerLevel <= 4 ? entityType("minecraft:sheep") : entityType("minecraft:cow");
    }

    private static void ensurePaddock(ServerLevel level, FactionData faction, StructureSlot slot, List<BlockPos> pens, EntityType<?> type) {
        Animal born;
        UUID slotId = slot.getId();
        ArrayList<Animal> ours = new ArrayList<Animal>();
        for (Animal a2 : level.getEntitiesOfClass(Animal.class, MaterializationManager.villageBox(faction), a -> a.isAlive() && FoodVisuals.isPaddockAnimalOf(a, slotId))) {
            if (a2.getType() == type) {
                ours.add(a2);
                continue;
            }
            a2.discard();
        }
        while (ours.size() > 3) {
            ((Animal)ours.remove(ours.size() - 1)).discard();
        }
        if (!MaterializationManager.villageReadable(level, faction)) {
            return;
        }
        for (int i = 0; ours.size() < 3 && i < pens.size() && (born = FoodVisuals.spawnAnimal(level, type, pens.get(i))) != null; ++i) {
            FoodVisuals.tagPaddockAnimal(born, faction.getId(), slotId);
            ours.add(born);
        }
    }

    public static int clearStrayLivestock(ServerLevel level, FactionData faction) {
        UUID id = faction.getId();
        HashSet<UUID> live = new HashSet<UUID>();
        for (StructureSlot slot : faction.getStructures()) {
            if (!FoodVisuals.isBuiltWorker(slot, "butcher")) continue;
            live.add(slot.getId());
        }
        int removed = 0;
        for (Animal a : level.getEntitiesOfClass(Animal.class, MaterializationManager.villageBox(faction), x -> x.getPersistentData().getIntArray(PADDOCK_FACTION_TAG).isPresent() && id.equals(UUIDUtil.uuidFromIntArray(x.getPersistentData().getIntArray(PADDOCK_FACTION_TAG).orElse(new int[4]))))) {
            UUID slotId;
            UUID uUID = slotId = a.getPersistentData().getIntArray(PADDOCK_SLOT_TAG).isPresent() ? UUIDUtil.uuidFromIntArray(a.getPersistentData().getIntArray(PADDOCK_SLOT_TAG).orElse(new int[4])) : null;
            if (slotId != null && live.contains(slotId)) continue;
            a.discard();
            ++removed;
        }
        if (removed > 0) {
            RecruitsVillages.LOGGER.info("Faction '{}': removed {} paddock animal(s) with no butcher to belong to", (Object)faction.getName(), (Object)removed);
        }
        return removed;
    }

    private static void tagPaddockAnimal(Animal animal, UUID factionId, UUID slotId) {
        animal.getPersistentData().putIntArray(PADDOCK_FACTION_TAG, UUIDUtil.uuidToIntArray(factionId));
        animal.getPersistentData().putIntArray(PADDOCK_SLOT_TAG, UUIDUtil.uuidToIntArray(slotId));
        animal.setPersistenceRequired();
    }

    private static boolean isPaddockAnimalOf(Animal animal, UUID slotId) {
        CompoundTag d = animal.getPersistentData();
        return d.getIntArray(PADDOCK_SLOT_TAG).isPresent() && slotId.equals(UUIDUtil.uuidFromIntArray(d.getIntArray(PADDOCK_SLOT_TAG).orElse(new int[4])));
    }

    private static void slayOne(ServerLevel level, List<BlockPos> pens, EntityType<?> type) {
        AABB box = FoodVisuals.paddockBox(pens);
        Iterator iterator = level.getEntitiesOfClass(Animal.class, box, x -> x.getType() == type && x.getPersistentData().getIntArray(PADDOCK_SLOT_TAG).isPresent()).iterator();
        if (iterator.hasNext()) {
            Animal a = (Animal)iterator.next();
            level.playSound(null, a.getX(), a.getY(), a.getZ(), FoodVisuals.deathSound(type), SoundSource.NEUTRAL, 1.0f, 1.0f);
            level.sendParticles((ParticleOptions)ParticleTypes.POOF, a.getX(), a.getY() + 0.4, a.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
            a.discard();
            return;
        }
    }

    @Nullable
    private static Animal spawnAnimal(ServerLevel level, EntityType<?> type, BlockPos pen) {
        Entity e = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (!(e instanceof Animal)) {
            if (e != null) {
                e.discard();
            }
            return null;
        }
        Animal animal = (Animal)e;
        animal.setPos((double)pen.getX() + 0.5, (double)(pen.getY() + 1), (double)pen.getZ() + 0.5);
        animal.setYRot(level.getRandom().nextFloat() * 360.0f);
        animal.setXRot(0.0f);
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(animal, level, level.getCurrentDifficultyAt(pen), EntitySpawnReason.MOB_SUMMONED, null);
        animal.setPersistenceRequired();
        level.addFreshEntity((Entity)animal);
        return animal;
    }

    private static SoundEvent deathSound(EntityType<?> type) {
        return type == entityType("minecraft:cow")
                ? BuiltInRegistries.SOUND_EVENT.get(Identifier.parse("minecraft:entity.cow.death")).map(reference -> reference.value()).orElse(SoundEvents.SHEEP_DEATH)
                : SoundEvents.SHEEP_DEATH;
    }

    private static AABB paddockBox(List<BlockPos> pens) {
        AABB box = new AABB(pens.get(0));
        for (BlockPos p : pens) {
            box = box.minmax(new AABB(p));
        }
        return box.inflate(3.0, 2.0, 3.0);
    }

    private static boolean active(FactionData faction) {
        return (Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get() != false && MaterializationManager.isMaterialized(faction.getId());
    }

    private static boolean isBuiltWorker(StructureSlot slot, String type) {
        return slot.isBuilt() && slot.isWorkerAssigned() && slot.getType().equals(type);
    }

    @Nullable
    private static BlockPos findBlock(ServerLevel level, FactionData faction, StructureSlot slot, Predicate<BlockState> match) {
        List<BlockPos> found = FoodVisuals.scanFootprint(level, faction, slot, match, true);
        return found.isEmpty() ? null : found.get(0);
    }

    private static List<BlockPos> findBlocks(ServerLevel level, FactionData faction, StructureSlot slot, Predicate<BlockState> match) {
        return FoodVisuals.scanFootprint(level, faction, slot, match, false);
    }

    private static List<BlockPos> scanFootprint(ServerLevel level, FactionData faction, StructureSlot slot, Predicate<BlockState> match, boolean firstOnly) {
        ArrayList<BlockPos> found = new ArrayList<BlockPos>();
        BlockPos cell = StructurePlacer.positionOf(faction, slot);
        if (cell == null) {
            return found;
        }
        Vec3i size = StructurePlacer.footprintOf(level, slot.getType());
        int half = Math.max(size.getX(), size.getZ()) / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.getY() + 1; ++dy) {
            for (int dx = -half; dx <= half; ++dx) {
                for (int dz = -half; dz <= half; ++dz) {
                    m.set(cell.getX() + dx, cell.getY() + dy, cell.getZ() + dz);
                    if (!match.test(level.getBlockState((BlockPos)m))) continue;
                    found.add(m.immutable());
                    if (!firstOnly) continue;
                    return found;
                }
            }
        }
        return found;
    }

    private FoodVisuals() {
    }
}

