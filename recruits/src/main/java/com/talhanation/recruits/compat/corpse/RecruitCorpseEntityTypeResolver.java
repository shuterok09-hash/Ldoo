package com.talhanation.recruits.compat.corpse;


import net.minecraft.world.entity.EntityTypes;
import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.init.ModEntityTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.CRC32;

public final class RecruitCorpseEntityTypeResolver {

    private static final Map<Integer, EntityType<? extends AbstractRecruitEntity>> RESOLVED_TYPES = new ConcurrentHashMap<>();

    private RecruitCorpseEntityTypeResolver() {
    }

    public static int getEntityTypeHash(AbstractRecruitEntity recruit) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(recruit.getType());
        return id == null ? 0 : stableHash(id);
    }

    @Nullable
    public static EntityType<? extends AbstractRecruitEntity> resolveEntityType(int hash, boolean companionFallback, Level level) {
        if (hash != 0) {
            EntityType<? extends AbstractRecruitEntity> cached = RESOLVED_TYPES.get(hash);
            if (cached != null) {
                return cached;
            }

            for (DeferredHolder<EntityType<?>, ? extends EntityType<?>> holder : ModEntityTypes.ENTITY_TYPES.getEntries()) {
                EntityType<?> rawType = holder.get();
                Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(rawType);
                if (id == null || !Main.MOD_ID.equals(id.getNamespace()) || stableHash(id) != hash) {
                    continue;
                }

                @SuppressWarnings("unchecked")
                EntityType<? extends AbstractRecruitEntity> recruitType = (EntityType<? extends AbstractRecruitEntity>) rawType;
                RESOLVED_TYPES.put(hash, recruitType);
                return recruitType;
            }
        }

        return companionFallback ? ModEntityTypes.SCOUT.get() : ModEntityTypes.RECRUIT.get();
    }

    private static int stableHash(Identifier id) {
        CRC32 crc32 = new CRC32();
        crc32.update(id.toString().getBytes(StandardCharsets.UTF_8));
        return (int) crc32.getValue();
    }
}
