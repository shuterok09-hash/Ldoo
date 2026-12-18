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
        double x = (double)center.getX() + 0.5;
        double y = (double)center.getY() + 1.5;
        double z = (double)center.getZ() + 0.5;
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, x, y, z, 30, 1.4, 0.8, 1.4, 0.0);
        level.sendParticles((ParticleOptions)ParticleTypes.WAX_OFF, x, y, z, 24, 1.2, 0.6, 1.2, 0.05);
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
        SoundEvent bell = (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value();
        for (int i = PENDING.size() - 1; i >= 0; --i) {
            PendingNote n = PENDING.get(i);
            if (n.delayTicks() > 0) {
                PENDING.set(i, new PendingNote(n.level(), n.x(), n.y(), n.z(), n.pitch(), n.delayTicks() - 1));
                continue;
            }
            n.level().playSound(null, n.x(), n.y(), n.z(), bell, SoundSource.BLOCKS, 0.9f, n.pitch());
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
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 1.2, pos.z, 16, 0.4, 0.7, 0.4, 0.0);
        level.sendParticles((ParticleOptions)ParticleTypes.POOF, pos.x, pos.y + 1.0, pos.z, 10, 0.25, 0.4, 0.25, 0.02);
        level.playSound(null, pos.x, pos.y, pos.z, farmer ? SoundEvents.VILLAGER_WORK_FARMER : SoundEvents.VILLAGER_WORK_BUTCHER, SoundSource.NEUTRAL, 1.0f, 1.0f);
    }

    public static void workerLevelUp(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 1.4, pos.z, 24, 0.4, 0.8, 0.4, 0.0);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1.0f, 1.0f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5f, 1.5f);
    }

    public static void foodProduced(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.sendParticles((ParticleOptions)ParticleTypes.COMPOSTER, pos.x, pos.y + 1.2, pos.z, 18, 0.4, 0.5, 0.4, 0.03);
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 1.4, pos.z, 10, 0.4, 0.5, 0.4, 0.0);
        level.playSound(null, pos.x, pos.y, pos.z, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.8f, 1.0f);
    }

    public static void foodDelivered(ServerLevel level, Vec3 pos, ItemStack food) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.sendParticles((ParticleOptions)new ItemParticleOption(ParticleTypes.ITEM, food.getItem()), pos.x, pos.y + 1.8, pos.z, 7, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, pos.x, pos.y, pos.z, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.5f, 1.6f);
    }

    public static void civilianSpawned(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 1.2, pos.z, 14, 0.4, 0.7, 0.4, 0.0);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.7f, 1.0f);
    }

    public static void civilianConverted(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.sendParticles((ParticleOptions)ParticleTypes.POOF, pos.x, pos.y + 1.0, pos.z, 20, 0.25, 0.5, 0.25, 0.03);
        level.sendParticles((ParticleOptions)ParticleTypes.FLASH, pos.x, pos.y + 1.0, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles((ParticleOptions)ParticleTypes.CRIT, pos.x, pos.y + 1.0, pos.z, 16, 0.3, 0.6, 0.3, 0.15);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.NEUTRAL, 0.7f, 1.3f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.NEUTRAL, 0.9f, 1.0f);
    }

    public static void recruitSpawned(ServerLevel level, Vec3 pos) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        level.sendParticles((ParticleOptions)ParticleTypes.POOF, pos.x, pos.y + 1.0, pos.z, 12, 0.3, 0.4, 0.3, 0.02);
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 1.2, pos.z, 8, 0.4, 0.6, 0.4, 0.0);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.NEUTRAL, 0.8f, 1.0f);
    }

    public static void structureRaised(ServerLevel level, BlockPos center, Vec3i size) {
        if (!((Boolean)RecruitsVillagesConfig.LIVE_EFFECTS.get()).booleanValue()) {
            return;
        }
        double x = (double)center.getX() + 0.5;
        double y = center.getY();
        double z = (double)center.getZ() + 0.5;
        double halfX = Math.max(1.0, (double)size.getX() / 2.0);
        double halfZ = Math.max(1.0, (double)size.getZ() / 2.0);
        double height = Math.max(2.0, (double)size.getY());
        level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, x, y + height * 0.5, z, 40, halfX * 0.5, height * 0.4, halfZ * 0.5, 0.03);
        for (int i = 0; i < 4; ++i) {
            double cx = x + ((i & 1) == 0 ? -halfX : halfX);
            double cz = z + ((i & 2) == 0 ? -halfZ : halfZ);
            level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, cx, y + 0.5, cz, 10, 0.1, height * 0.3, 0.1, 0.02);
        }
        level.playSound(null, center, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 0.9f);
        level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.4f, 1.4f);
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
        Block block = level.getBlockState(bell).getBlock();
        if (block instanceof BellBlock) {
            BellBlock b = (BellBlock)block;
            b.attemptToRing((Level)level, bell, Direction.NORTH);
        }
    }

    private static BlockPos findBell(ServerLevel level, BlockPos center) {
        Vec3i size = StructurePlacer.footprintOf(level, "town_hall");
        int hx = size.getX() / 2 + 1;
        int hz = size.getZ() / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.getY() + 3; ++dy) {
            for (int dx = -hx; dx <= hx; ++dx) {
                for (int dz = -hz; dz <= hz; ++dz) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.getBlockState((BlockPos)m).is(Blocks.BELL)) continue;
                    return m.immutable();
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
        SoundEvent note = (SoundEvent)((Holder.Reference)SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(variant)).value();
        level.playSound(null, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, note, SoundSource.RECORDS, 8.0f, 1.0f);
    }

    private LiveEffects() {
    }

    private record PendingTask(Runnable task, int delayTicks) {
    }

    private record PendingNote(ServerLevel level, double x, double y, double z, float pitch, int delayTicks) {
    }
}

