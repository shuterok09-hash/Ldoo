/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class LiveEffects {
    private static final List<PendingNote> PENDING = new ArrayList<PendingNote>();
    private static final List<PendingTask> TASKS = new ArrayList<PendingTask>();
    private static final int HORN_PONDER = 0;
    private static final int HORN_SING = 1;
    private static final int HORN_SEEK = 2;

    public static void queueTask(int delayTicks, Runnable task) {
        TASKS.add(new PendingTask(task, delayTicks));
    }

    public static void taxCollected(ServerLevel level, BlockPos center) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        double x = (double)center.m_123341_() + 0.5;
        double y = (double)center.m_123342_() + 1.5;
        double z = (double)center.m_123343_() + 0.5;
        level.m_8767_((ParticleOptions)ParticleTypes.f_123748_, x, y, z, 30, 1.4, 0.8, 1.4, 0.0);
        level.m_8767_((ParticleOptions)ParticleTypes.f_175829_, x, y, z, 24, 1.2, 0.6, 1.2, 0.05);
        LiveEffects.queueNote(level, x, y, z, 1.0f, 0);
        LiveEffects.queueNote(level, x, y, z, 1.26f, 3);
        LiveEffects.queueNote(level, x, y, z, 1.498f, 6);
    }

    private static void queueNote(ServerLevel level, double x, double y, double z, float pitch, int delayTicks) {
        PENDING.add(new PendingNote(level, x, y, z, pitch, delayTicks));
    }

    public static void tickSounds() {
        LiveEffects.drainNotes();
        LiveEffects.drainTasks();
    }

    private static void drainNotes() {
        if (PENDING.isEmpty()) {
            return;
        }
        SoundEvent bell = (SoundEvent)SoundEvents.f_12210_.m_203334_();
        for (int i = PENDING.size() - 1; i >= 0; --i) {
            PendingNote n = PENDING.get(i);
            if (n.delayTicks() > 0) {
                PENDING.set(i, new PendingNote(n.level(), n.x(), n.y(), n.z(), n.pitch(), n.delayTicks() - 1));
                continue;
            }
            n.level().m_6263_(null, n.x(), n.y(), n.z(), bell, SoundSource.BLOCKS, 0.9f, n.pitch());
            PENDING.remove(i);
        }
    }

    private static void drainTasks() {
        if (TASKS.isEmpty()) {
            return;
        }
        for (int i = TASKS.size() - 1; i >= 0; --i) {
            PendingTask t = TASKS.get(i);
            if (t.delayTicks() > 0) {
                TASKS.set(i, new PendingTask(t.task(), t.delayTicks() - 1));
                continue;
            }
            TASKS.remove(i);
            t.task().run();
        }
    }

    public static void workerHired(ServerLevel level, Vec3 pos, boolean farmer) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)ParticleTypes.f_123748_, pos.f_82479_, pos.f_82480_ + 1.2, pos.f_82481_, 16, 0.4, 0.7, 0.4, 0.0);
        level.m_8767_((ParticleOptions)ParticleTypes.f_123759_, pos.f_82479_, pos.f_82480_ + 1.0, pos.f_82481_, 10, 0.25, 0.4, 0.25, 0.02);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, farmer ? SoundEvents.f_12567_ : SoundEvents.f_12564_, SoundSource.NEUTRAL, 1.0f, 1.0f);
    }

    public static void workerLevelUp(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)ParticleTypes.f_123748_, pos.f_82479_, pos.f_82480_ + 1.4, pos.f_82481_, 24, 0.4, 0.8, 0.4, 0.0);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, SoundEvents.f_12504_, SoundSource.NEUTRAL, 1.0f, 1.0f);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, SoundEvents.f_12275_, SoundSource.NEUTRAL, 0.5f, 1.5f);
    }

    public static void foodProduced(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)ParticleTypes.f_123749_, pos.f_82479_, pos.f_82480_ + 1.2, pos.f_82481_, 18, 0.4, 0.5, 0.4, 0.03);
        level.m_8767_((ParticleOptions)ParticleTypes.f_123748_, pos.f_82479_, pos.f_82480_ + 1.4, pos.f_82481_, 10, 0.4, 0.5, 0.4, 0.0);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, (SoundEvent)SoundEvents.f_12210_.m_203334_(), SoundSource.NEUTRAL, 0.8f, 1.0f);
    }

    public static void foodDelivered(ServerLevel level, Vec3 pos, ItemStack food) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)new ItemParticleOption(ParticleTypes.f_123752_, food), pos.f_82479_, pos.f_82480_ + 1.8, pos.f_82481_, 7, 0.2, 0.2, 0.2, 0.05);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, (SoundEvent)SoundEvents.f_12211_.m_203334_(), SoundSource.NEUTRAL, 0.5f, 1.6f);
    }

    public static void civilianSpawned(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)ParticleTypes.f_123748_, pos.f_82479_, pos.f_82480_ + 1.2, pos.f_82481_, 14, 0.4, 0.7, 0.4, 0.0);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, SoundEvents.f_12509_, SoundSource.NEUTRAL, 0.7f, 1.0f);
    }

    public static void civilianConverted(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)ParticleTypes.f_123759_, pos.f_82479_, pos.f_82480_ + 1.0, pos.f_82481_, 20, 0.25, 0.5, 0.25, 0.03);
        level.m_8767_((ParticleOptions)ParticleTypes.f_123747_, pos.f_82479_, pos.f_82480_ + 1.0, pos.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
        level.m_8767_((ParticleOptions)ParticleTypes.f_123797_, pos.f_82479_, pos.f_82480_ + 1.0, pos.f_82481_, 16, 0.3, 0.6, 0.3, 0.15);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, SoundEvents.f_12644_, SoundSource.NEUTRAL, 0.7f, 1.3f);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, SoundEvents.f_11677_, SoundSource.NEUTRAL, 0.9f, 1.0f);
    }

    public static void recruitSpawned(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.m_8767_((ParticleOptions)ParticleTypes.f_123759_, pos.f_82479_, pos.f_82480_ + 1.0, pos.f_82481_, 12, 0.3, 0.4, 0.3, 0.02);
        level.m_8767_((ParticleOptions)ParticleTypes.f_123748_, pos.f_82479_, pos.f_82480_ + 1.2, pos.f_82481_, 8, 0.4, 0.6, 0.4, 0.0);
        level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, SoundEvents.f_11677_, SoundSource.NEUTRAL, 0.8f, 1.0f);
    }

    public static void structureRaised(ServerLevel level, BlockPos center, Vec3i size) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        double x = (double)center.m_123341_() + 0.5;
        double y = center.m_123342_();
        double z = (double)center.m_123343_() + 0.5;
        double halfX = Math.max(1.0, (double)size.m_123341_() / 2.0);
        double halfZ = Math.max(1.0, (double)size.m_123343_() / 2.0);
        double height = Math.max(2.0, (double)size.m_123342_());
        level.m_8767_((ParticleOptions)ParticleTypes.f_123796_, x, y + height * 0.5, z, 40, halfX * 0.5, height * 0.4, halfZ * 0.5, 0.03);
        for (int i = 0; i < 4; ++i) {
            double cx = x + ((i & 1) == 0 ? -halfX : halfX);
            double cz = z + ((i & 2) == 0 ? -halfZ : halfZ);
            level.m_8767_((ParticleOptions)ParticleTypes.f_123810_, cx, y + 0.5, cz, 10, 0.1, height * 0.3, 0.1, 0.02);
        }
        level.m_5594_(null, center, SoundEvents.f_11671_, SoundSource.BLOCKS, 1.0f, 0.9f);
        level.m_5594_(null, center, SoundEvents.f_11736_, SoundSource.BLOCKS, 0.4f, 1.4f);
    }

    public static void ringTownHallBell(ServerLevel level, BlockPos center) {
        BlockPos bell = LiveEffects.findBell(level, center);
        if (bell == null) {
            return;
        }
        LiveEffects.ringBellOnce(level, bell);
        LiveEffects.queueTask(60, () -> LiveEffects.ringBellOnce(level, bell));
        LiveEffects.queueTask(120, () -> LiveEffects.ringBellOnce(level, bell));
    }

    private static void ringBellOnce(ServerLevel level, BlockPos bell) {
        Block block = level.m_8055_(bell).m_60734_();
        if (block instanceof BellBlock) {
            BellBlock b = (BellBlock)block;
            b.m_49712_((Level)level, bell, Direction.NORTH);
        }
    }

    private static BlockPos findBell(ServerLevel level, BlockPos center) {
        Vec3i size = StructurePlacer.footprintOf(level, "town_hall");
        int hx = size.m_123341_() / 2 + 1;
        int hz = size.m_123343_() / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.m_123342_() + 3; ++dy) {
            for (int dx = -hx; dx <= hx; ++dx) {
                for (int dz = -hz; dz <= hz; ++dz) {
                    m.m_122178_(center.m_123341_() + dx, center.m_123342_() + dy, center.m_123343_() + dz);
                    if (!level.m_8055_((BlockPos)m).m_60713_(Blocks.f_50680_)) continue;
                    return m.m_7949_();
                }
            }
        }
        return null;
    }

    public static void warHorn(ServerLevel level, BlockPos pos) {
        LiveEffects.horn(level, pos, 2);
    }

    public static void repelHorn(ServerLevel level, BlockPos pos) {
        LiveEffects.horn(level, pos, 0);
    }

    public static void conquestHorn(ServerLevel level, BlockPos pos) {
        LiveEffects.horn(level, pos, 1);
    }

    private static void horn(ServerLevel level, BlockPos pos, int variant) {
        SoundEvent note = (SoundEvent)((Holder.Reference)SoundEvents.f_215702_.get(variant)).m_203334_();
        level.m_6263_(null, (double)pos.m_123341_() + 0.5, (double)pos.m_123342_() + 0.5, (double)pos.m_123343_() + 0.5, note, SoundSource.RECORDS, 8.0f, 1.0f);
    }

    private LiveEffects() {
    }

    private record PendingTask(Runnable task, int delayTicks) {
    }

    private record PendingNote(ServerLevel level, double x, double y, double z, float pitch, int delayTicks) {
    }
}

