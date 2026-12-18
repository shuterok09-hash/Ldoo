package com.talhanation.recruits.init;

import com.talhanation.recruits.Main;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Optional;
import java.util.UUID;

/**
 * Custom synchronized entity-data serializers owned by Recruits.
 *
 * NeoForge 26.2 requires modded serializers to be registered in its
 * dedicated registry instead of the vanilla EntityDataSerializers list.
 */
public final class ModEntityDataSerializers {
    public static final DeferredRegister<EntityDataSerializer<?>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.ENTITY_DATA_SERIALIZERS, Main.MOD_ID);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<Optional<UUID>>> OPTIONAL_UUID =
            SERIALIZERS.register("optional_uuid",
                    () -> EntityDataSerializer.forValueType(UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional)));

    private ModEntityDataSerializers() {
    }
}
