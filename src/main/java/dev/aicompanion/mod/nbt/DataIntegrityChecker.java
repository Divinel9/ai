package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.ArrayList;
import java.util.List;

/**
 * Verifies data integrity after loading NBT data.
 * Checks required fields, validates numeric ranges, and reports corruption.
 */
public final class DataIntegrityChecker {

    private static final String[] REQUIRED_KEYS = {
        "CompanionDataVersion"
    };

    private static final String[] RECOMMENDED_KEYS = {
        "PersonalityType", "RelationshipData"
    };

    private DataIntegrityChecker() {}

    /**
     * Run all integrity checks on the given compound.
     *
     * @return 0 if valid, 1 if null, 2 if corruption detected
     */
    public static int check(NbtCompound nbt) {
        if (nbt == null) {
            return 1;
        }
        List<String> issues = collectIssues(nbt);
        if (!issues.isEmpty()) {
            for (String issue : issues) {
                AiCompanionMod.LOGGER.warn("DataIntegrityChecker: {}", issue);
            }
            return 2;
        }
        return 0;
    }

    /**
     * Collect all integrity issues without logging.
     */
    public static List<String> collectIssues(NbtCompound nbt) {
        List<String> issues = new ArrayList<>();
        if (nbt == null) {
            issues.add("NBT compound is null");
            return issues;
        }

        checkRequiredKeys(nbt, issues);
        checkRecommendedKeys(nbt, issues);
        checkChecksumIfPresent(nbt, issues);
        checkRanges(nbt, issues);

        return issues;
    }

    /**
     * Check if a specific section has valid data.
     */
    public static boolean isSectionValid(NbtCompound nbt, String sectionName) {
        if (nbt == null || sectionName == null) {
            return false;
        }
        try {
            if (!nbt.contains(sectionName)) {
                return false;
            }
            NbtCompound section = nbt.getCompound(sectionName);
            return section != null && !section.getKeys().isEmpty();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DataIntegrityChecker: section '{}' read failed", sectionName, e);
            return false;
        }
    }

    /**
     * Validate that an integer field is within the given range.
     */
    public static boolean isInRange(NbtCompound nbt, String key, int min, int max) {
        if (nbt == null || !nbt.contains(key)) {
            return false;
        }
        try {
            int value = nbt.getInt(key);
            return value >= min && value <= max;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Validate that a double field is within the given range.
     */
    public static boolean isDoubleInRange(NbtCompound nbt, String key, double min, double max) {
        if (nbt == null || !nbt.contains(key)) {
            return false;
        }
        try {
            double value = nbt.getDouble(key);
            return value >= min && value <= max;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Check if data has corruption based on checksum.
     */
    public static boolean hasCorruption(NbtCompound nbt) {
        if (nbt == null) {
            return true;
        }
        return !NbtCorruptionDetector.validateChecksum(nbt);
    }

    private static void checkRequiredKeys(NbtCompound nbt, List<String> issues) {
        for (String key : REQUIRED_KEYS) {
            if (!nbt.contains(key)) {
                issues.add("Missing required key: " + key);
            }
        }
    }

    private static void checkRecommendedKeys(NbtCompound nbt, List<String> issues) {
        for (String key : RECOMMENDED_KEYS) {
            if (!nbt.contains(key)) {
                issues.add("Missing recommended key: " + key);
            }
        }
    }

    private static void checkChecksumIfPresent(NbtCompound nbt, List<String> issues) {
        if (!NbtCorruptionDetector.validateChecksum(nbt)) {
            issues.add("Checksum mismatch detected - data may be corrupted");
        }
    }

    private static void checkRanges(NbtCompound nbt, List<String> issues) {
        if (nbt.contains("RelationshipData")) {
            try {
                NbtCompound rel = nbt.getCompound("RelationshipData");
                if (rel.contains("TrustLevel")) {
                    int trust = rel.getInt("TrustLevel");
                    if (trust < 0 || trust > 100) {
                        issues.add("TrustLevel out of range [0,100]: " + trust);
                    }
                }
            } catch (Exception e) {
                issues.add("Failed to validate RelationshipData ranges");
            }
        }
    }
}
