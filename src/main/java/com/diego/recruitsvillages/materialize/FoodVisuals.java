/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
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
    private static final Predicate<BlockState> FIELD_CENTRE = s -> s.m_60713_(Blocks.f_50609_) && s.m_61138_((Property)BlockStateProperties.f_61362_) && (Boolean)s.m_61143_((Property)BlockStateProperties.f_61362_) != false;
    private static final Predicate<BlockState> PADDOCK_PAD = s -> s.m_60713_(Blocks.f_50546_);
    private static final Predicate<BlockState> SMOKER = s -> s.m_60713_(Blocks.f_50619_);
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
        CropBlock wheat = (CropBlock)Blocks.f_50092_;
        for (BlockPos soil : FoodVisuals.fieldSoil(level, centre)) {
            BlockState grown;
            BlockState cropState;
            BlockPos crop = soil.m_7494_();
            if (level.m_8055_(soil).m_60713_(Blocks.f_50493_)) {
                level.m_7731_(soil, (BlockState)Blocks.f_50093_.m_49966_().m_61124_((Property)FarmBlock.f_53243_, (Comparable)Integer.valueOf(7)), 34);
                level.m_7731_(crop, Blocks.f_50092_.m_49966_(), 34);
            } else if (level.m_8055_(soil).m_60713_(Blocks.f_50093_) && !level.m_8055_(crop).m_60713_(Blocks.f_50092_)) {
                level.m_7731_(crop, Blocks.f_50092_.m_49966_(), 34);
            }
            if (!(cropState = level.m_8055_(crop)).m_60713_(Blocks.f_50092_)) continue;
            if (!wheat.m_52307_(cropState)) {
                wheat.m_214148_(level, level.m_213780_(), crop, cropState);
                level.m_46796_(1505, crop, 0);
            }
            if (!ripen || !(grown = level.m_8055_(crop)).m_60713_(Blocks.f_50092_) || wheat.m_52307_(grown)) continue;
            level.m_7731_(crop, (BlockState)grown.m_61124_((Property)CropBlock.f_52244_, (Comparable)Integer.valueOf(7)), 34);
        }
    }

    private static void cutField(ServerLevel level, BlockPos centre) {
        SoundType sound = Blocks.f_50092_.m_49966_().m_60827_();
        int idx = 0;
        for (BlockPos soil : FoodVisuals.fieldSoil(level, centre)) {
            BlockPos crop = soil.m_7494_();
            BlockState cs = level.m_8055_(crop);
            if (!cs.m_60713_(Blocks.f_50092_)) continue;
            level.m_8767_((ParticleOptions)new BlockParticleOption(ParticleTypes.f_123794_, cs), (double)crop.m_123341_() + 0.5, (double)crop.m_123342_() + 0.3, (double)crop.m_123343_() + 0.5, 6, 0.25, 0.1, 0.25, 0.0);
            level.m_7731_(crop, Blocks.f_50016_.m_49966_(), 34);
            if (idx % 9 == 0) {
                level.m_5594_(null, crop, sound.m_56775_(), SoundSource.BLOCKS, 0.7f, sound.m_56774_());
            }
            ++idx;
        }
    }

    private static void replantField(ServerLevel level, BlockPos centre) {
        if (!level.m_46749_(centre)) {
            return;
        }
        SoundType sound = Blocks.f_50092_.m_49966_().m_60827_();
        int idx = 0;
        for (BlockPos soil : FoodVisuals.fieldSoil(level, centre)) {
            if (!level.m_8055_(soil).m_60713_(Blocks.f_50093_)) {
                level.m_7731_(soil, (BlockState)Blocks.f_50093_.m_49966_().m_61124_((Property)FarmBlock.f_53243_, (Comparable)Integer.valueOf(7)), 34);
            }
            BlockPos crop = soil.m_7494_();
            level.m_7731_(crop, Blocks.f_50092_.m_49966_(), 34);
            if (idx % 9 == 0) {
                level.m_5594_(null, crop, sound.m_56777_(), SoundSource.BLOCKS, 0.7f, sound.m_56774_());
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
                cells.add(new BlockPos(centre.m_123341_() + dx, soilY, centre.m_123343_() + dz));
            }
        }
        return cells;
    }

    private static int soilLayer(ServerLevel level, BlockPos centre) {
        int[][] ring = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int y : new int[]{centre.m_123342_(), centre.m_123342_() - 1}) {
            for (int[] d : ring) {
                BlockState s = level.m_8055_(new BlockPos(centre.m_123341_() + d[0], y, centre.m_123343_() + d[1]));
                if (!s.m_60713_(Blocks.f_50093_) && !s.m_60713_(Blocks.f_50493_)) continue;
                return y;
            }
        }
        return centre.m_123342_();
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
            if (level.m_46749_((BlockPos)pens.get(0))) {
                FoodVisuals.ensurePaddock(level, faction, slot, pens, type);
            }
        });
    }

    private static EntityType<?> animalType(int workerLevel) {
        return workerLevel <= 4 ? EntityType.f_20520_ : EntityType.f_20557_;
    }

    private static void ensurePaddock(ServerLevel level, FactionData faction, StructureSlot slot, List<BlockPos> pens, EntityType<?> type) {
        Animal born;
        UUID slotId = slot.getId();
        ArrayList<Animal> ours = new ArrayList<Animal>();
        for (Animal a2 : level.m_6443_(Animal.class, MaterializationManager.villageBox(faction), a -> a.m_6084_() && FoodVisuals.isPaddockAnimalOf(a, slotId))) {
            if (a2.m_6095_() == type) {
                ours.add(a2);
                continue;
            }
            a2.m_146870_();
        }
        while (ours.size() > 3) {
            ((Animal)ours.remove(ours.size() - 1)).m_146870_();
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
        for (Animal a : level.m_6443_(Animal.class, MaterializationManager.villageBox(faction), x -> x.getPersistentData().m_128403_(PADDOCK_FACTION_TAG) && id.equals(x.getPersistentData().m_128342_(PADDOCK_FACTION_TAG)))) {
            UUID slotId;
            UUID uUID = slotId = a.getPersistentData().m_128403_(PADDOCK_SLOT_TAG) ? a.getPersistentData().m_128342_(PADDOCK_SLOT_TAG) : null;
            if (slotId != null && live.contains(slotId)) continue;
            a.m_146870_();
            ++removed;
        }
        if (removed > 0) {
            RecruitsVillages.LOGGER.info("Faction '{}': removed {} paddock animal(s) with no butcher to belong to", (Object)faction.getName(), (Object)removed);
        }
        return removed;
    }

    private static void tagPaddockAnimal(Animal animal, UUID factionId, UUID slotId) {
        animal.getPersistentData().m_128362_(PADDOCK_FACTION_TAG, factionId);
        animal.getPersistentData().m_128362_(PADDOCK_SLOT_TAG, slotId);
        animal.m_21530_();
    }

    private static boolean isPaddockAnimalOf(Animal animal, UUID slotId) {
        CompoundTag d = animal.getPersistentData();
        return d.m_128403_(PADDOCK_SLOT_TAG) && slotId.equals(d.m_128342_(PADDOCK_SLOT_TAG));
    }

    private static void slayOne(ServerLevel level, List<BlockPos> pens, EntityType<?> type) {
        AABB box = FoodVisuals.paddockBox(pens);
        Iterator iterator = level.m_6443_(Animal.class, box, x -> x.m_6095_() == type && x.getPersistentData().m_128403_(PADDOCK_SLOT_TAG)).iterator();
        if (iterator.hasNext()) {
            Animal a = (Animal)iterator.next();
            level.m_6263_(null, a.m_20185_(), a.m_20186_(), a.m_20189_(), FoodVisuals.deathSound(type), SoundSource.NEUTRAL, 1.0f, 1.0f);
            level.m_8767_((ParticleOptions)ParticleTypes.f_123759_, a.m_20185_(), a.m_20186_() + 0.4, a.m_20189_(), 12, 0.3, 0.3, 0.3, 0.02);
            a.m_146870_();
            return;
        }
    }

    @Nullable
    private static Animal spawnAnimal(ServerLevel level, EntityType<?> type, BlockPos pen) {
        Entity e = type.m_20615_((Level)level);
        if (!(e instanceof Animal)) {
            if (e != null) {
                e.m_146870_();
            }
            return null;
        }
        Animal animal = (Animal)e;
        animal.m_7678_((double)pen.m_123341_() + 0.5, (double)(pen.m_123342_() + 1), (double)pen.m_123343_() + 0.5, level.m_213780_().m_188501_() * 360.0f, 0.0f);
        animal.m_6518_((ServerLevelAccessor)level, level.m_6436_(pen), MobSpawnType.MOB_SUMMONED, null, null);
        animal.m_21530_();
        level.m_7967_((Entity)animal);
        return animal;
    }

    private static SoundEvent deathSound(EntityType<?> type) {
        return type == EntityType.f_20557_ ? SoundEvents.f_11831_ : SoundEvents.f_12342_;
    }

    private static AABB paddockBox(List<BlockPos> pens) {
        AABB box = new AABB(pens.get(0));
        for (BlockPos p : pens) {
            box = box.m_82367_(new AABB(p));
        }
        return box.m_82377_(3.0, 2.0, 3.0);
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
        int half = Math.max(size.m_123341_(), size.m_123343_()) / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.m_123342_() + 1; ++dy) {
            for (int dx = -half; dx <= half; ++dx) {
                for (int dz = -half; dz <= half; ++dz) {
                    m.m_122178_(cell.m_123341_() + dx, cell.m_123342_() + dy, cell.m_123343_() + dz);
                    if (!match.test(level.m_8055_((BlockPos)m))) continue;
                    found.add(m.m_7949_());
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

