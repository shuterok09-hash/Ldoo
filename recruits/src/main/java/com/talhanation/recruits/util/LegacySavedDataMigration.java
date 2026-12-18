package com.talhanation.recruits.util;

import com.talhanation.recruits.Main;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

/**
 * Imports legacy flat Recruits SavedData files into the namespaced 26.2 layout.
 *
 * The old files are intentionally retained as backups. Migration only runs when
 * the new namespaced file is absent, so a later startup prefers the migrated file.
 */
public final class LegacySavedDataMigration {

    private LegacySavedDataMigration() {
    }

    public static <T extends SavedData> T getOrMigrateFromFlatFile(
            ServerLevel requestedLevel,
            SavedDataType<T> type,
            String legacyFileName,
            Function<CompoundTag, T> decoder
    ) {
        // These records describe server-world state, not an individual dimension.
        ServerLevel overworld = requestedLevel.getServer().overworld();
        var storage = overworld.getDataStorage();

        T cached = storage.get(type);
        if (cached != null) {
            return cached;
        }

        Path dataDirectory = requestedLevel.getServer()
                .getWorldPath(LevelResource.ROOT)
                .resolve("data");
        Identifier id = type.id();
        Path namespacedFile = dataDirectory
                .resolve(id.getNamespace())
                .resolve(id.getPath() + ".dat");

        // A current-format file always wins over a legacy backup.
        if (Files.isRegularFile(namespacedFile)) {
            return storage.computeIfAbsent(type);
        }

        Path legacyFile = dataDirectory.resolve(legacyFileName + ".dat");
        if (!Files.isRegularFile(legacyFile)) {
            return storage.computeIfAbsent(type);
        }

        try {
            CompoundTag legacyTag = storage.readTagFromDisk(legacyFile, null, 0);
            T migrated = decoder.apply(legacyTag);
            migrated.setDirty();
            storage.set(type, migrated);

            Main.LOGGER.info(
                    "Imported legacy Recruits SavedData '{}' into {}/{}; keeping the original file as a backup",
                    legacyFileName,
                    id.getNamespace(),
                    id.getPath()
            );
            return migrated;
        } catch (IOException | RuntimeException exception) {
            Main.LOGGER.error(
                    "Could not import legacy Recruits SavedData '{}'; the original file was left untouched",
                    legacyFileName,
                    exception
            );
            return storage.computeIfAbsent(type);
        }
    }
}
