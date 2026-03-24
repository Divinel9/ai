package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Exports companion data to a portable JSON-like map format
 * and imports it back. Supports cross-server transfer.
 */
public final class DataExportHelper {

    private static final String EXPORT_VERSION_KEY = "ExportVersion";
    private static final int EXPORT_VERSION = 1;
    private static final String[] EXPORTABLE_SECTIONS = {
        "PersonalityType", "RelationshipData", "MemoryData",
        "EmotionData", "ConfidenceData", "LearningData",
        "CompanionDataVersion"
    };

    private DataExportHelper() {}

    /**
     * Export an NBT compound to a string map for JSON serialization.
     *
     * @return map of key-value pairs, or empty map on failure
     */
    public static Map<String, String> exportToMap(NbtCompound nbt) {
        Map<String, String> result = new LinkedHashMap<>();
        if (nbt == null) {
            return result;
        }
        try {
            result.put(EXPORT_VERSION_KEY, String.valueOf(EXPORT_VERSION));
            for (String section : EXPORTABLE_SECTIONS) {
                if (nbt.contains(section)) {
                    result.put(section, nbt.get(section).toString());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataExportHelper: export failed", e);
        }
        return result;
    }

    /**
     * Export the full NBT compound to its string representation.
     *
     * @return serialized string, or empty string on failure
     */
    public static String exportToString(NbtCompound nbt) {
        if (nbt == null) {
            return "";
        }
        try {
            return nbt.toString();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataExportHelper: string export failed", e);
            return "";
        }
    }

    /**
     * Import data from a map into an NBT compound, merging with existing data.
     *
     * @return 0 on success, 1 if inputs are null, 2 on version mismatch
     */
    public static int importFromMap(NbtCompound target, Map<String, String> data) {
        if (target == null || data == null) {
            return 1;
        }
        try {
            String exportVersion = data.get(EXPORT_VERSION_KEY);
            if (exportVersion != null) {
                int version = Integer.parseInt(exportVersion);
                if (version > EXPORT_VERSION) {
                    AiCompanionMod.LOGGER.warn("DataExportHelper: export version {} is newer than supported {}", version, EXPORT_VERSION);
                    return 2;
                }
            }
            for (Map.Entry<String, String> entry : data.entrySet()) {
                if (!EXPORT_VERSION_KEY.equals(entry.getKey())) {
                    target.putString(entry.getKey() + "_Imported", entry.getValue());
                }
            }
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("DataExportHelper: import failed", e);
            return 1;
        }
    }

    /**
     * Validate that an export map has the minimum required fields.
     */
    public static boolean isValidExport(Map<String, String> data) {
        if (data == null || data.isEmpty()) {
            return false;
        }
        return data.containsKey(EXPORT_VERSION_KEY) && data.containsKey("CompanionDataVersion");
    }

    /**
     * List all keys that would be exported from the given compound.
     */
    public static Set<String> listExportableKeys(NbtCompound nbt) {
        Map<String, String> exported = exportToMap(nbt);
        exported.remove(EXPORT_VERSION_KEY);
        return exported.keySet();
    }
}
