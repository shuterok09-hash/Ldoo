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
        Entity mount = level.m_8791_(mountId);
        return mount != null && mount.m_6084_() ? mount : null;
    }

    public static void follow(ServerLevel level, AbstractRecruitEntity recruit) {
        Entity mount = Mounts.mountOf(level, recruit);
        if (mount != null) {
            mount.m_6021_(recruit.m_20185_(), recruit.m_20186_(), recruit.m_20189_());
        }
    }

    public static void discard(ServerLevel level, AbstractRecruitEntity recruit) {
        Entity mount = Mounts.mountOf(level, recruit);
        if (mount != null) {
            mount.m_146870_();
        }
    }

    private Mounts() {
    }
}

