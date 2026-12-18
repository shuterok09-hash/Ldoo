/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class Mounts {
    @Nullable
    public static Entity mountOf(ServerLevel level, AbstractRecruitEntity recruit) {
        UUID mountId = recruit.getMountUUID();
        if (mountId == null) {
            return null;
        }
        Entity mount = level.getEntity(mountId);
        return mount != null && mount.isAlive() ? mount : null;
    }

    public static void follow(ServerLevel level, AbstractRecruitEntity recruit) {
        Entity mount = Mounts.mountOf(level, recruit);
        if (mount != null) {
            mount.teleportTo(recruit.getX(), recruit.getY(), recruit.getZ());
        }
    }

    public static void discard(ServerLevel level, AbstractRecruitEntity recruit) {
        Entity mount = Mounts.mountOf(level, recruit);
        if (mount != null) {
            mount.discard();
        }
    }

    private Mounts() {
    }
}

