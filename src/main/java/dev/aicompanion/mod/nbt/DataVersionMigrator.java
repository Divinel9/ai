package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Migrates companion data between versions using sequential transforms.
 * Supports V1 to V2 to V3 chained migration with default field injection.
 */
public final class DataVersionMigrator {

    private static final String VERSION_KEY = "CompanionDataVersion";
    private static final int CURRENT_VERSION = 3;

    private final TreeMap<Integer, Consumer<NbtCompound>> migrations = new TreeMap<>();

    public DataVersionMigrator() {
        migrations.put(0, this::migrateV0ToV1);
        migrations.put(1, this::migrateV1ToV2);
        migrations.put(2, this::migrateV2ToV3);
    }

    /**
     * Apply all necessary migrations sequentially.
     *
     * @return 0 on success, 1 if nbt is null, 2 on migration error
     */
    public int migrate(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        int storedVersion = SafeNbtReader.getIntOrDefault(nbt, VERSION_KEY, 0);
        if (storedVersion >= CURRENT_VERSION) {
            return 0;
        }

        for (int v = storedVersion; v < CURRENT_VERSION; v++) {
            Consumer<NbtCompound> migration = migrations.get(v);
            if (migration == null) {
                AiCompanionMod.LOGGER.warn("DataVersionMigrator: no migration defined for version {}", v);
                continue;
            }
            try {
                AiCompanionMod.LOGGER.info("DataVersionMigrator: migrating v{} -> v{}", v, v + 1);
                migration.accept(nbt);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.error("DataVersionMigrator: migration v{} -> v{} failed", v, v + 1, e);
                return 2;
            }
        }
        nbt.putInt(VERSION_KEY, CURRENT_VERSION);
        return 0;
    }

    /**
     * Check if data needs migration.
     */
    public boolean needsMigration(NbtCompound nbt) {
        if (nbt == null) {
            return false;
        }
        return SafeNbtReader.getIntOrDefault(nbt, VERSION_KEY, 0) < CURRENT_VERSION;
    }

    /**
     * Get the stored version of the data.
     */
    public int storedVersion(NbtCompound nbt) {
        return SafeNbtReader.getIntOrDefault(nbt, VERSION_KEY, 0);
    }

    public int currentVersion() {
        return CURRENT_VERSION;
    }

    private void migrateV0ToV1(NbtCompound nbt) {
        if (!nbt.contains("RelationshipData")) {
            NbtCompound rel = new NbtCompound();
            rel.putInt("TrustLevel", 50);
            rel.putInt("Affinity", 0);
            nbt.put("RelationshipData", rel);
        }
        if (!nbt.contains("PersonalityType")) {
            nbt.putString("PersonalityType", "BALANCED");
        }
    }

    private void migrateV1ToV2(NbtCompound nbt) {
        if (!nbt.contains("MemoryData")) {
            nbt.put("MemoryData", new NbtCompound());
        }
        if (!nbt.contains("EmotionData")) {
            NbtCompound emotion = new NbtCompound();
            emotion.putString("CurrentEmotion", "NEUTRAL");
            emotion.putDouble("Intensity", 0.5);
            nbt.put("EmotionData", emotion);
        }
    }

    private void migrateV2ToV3(NbtCompound nbt) {
        if (!nbt.contains("ConfidenceData")) {
            NbtCompound conf = new NbtCompound();
            conf.putDouble("OverallConfidence", 0.5);
            nbt.put("ConfidenceData", conf);
        }
        if (!nbt.contains("LearningData")) {
            nbt.put("LearningData", new NbtCompound());
        }
    }
}
