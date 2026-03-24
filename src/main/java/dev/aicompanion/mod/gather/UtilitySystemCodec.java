package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

final class UtilitySystemCodec {
    static final String KEY_USAGE = "usage";
    static final String KEY_EVENT = "event";
    static final String KEY_SHARED = "shared";
    static final String KEY_SYSTEMS = "systems";
    static final String KEY_ERRORS = "errors";
    static final String KEY_VERSION = "version";
    static final int NBT_VERSION = 3;
    static final int MAX_SERIALIZED_ENTRIES = 200;

    NbtCompound encode(Map<String, Integer> usageCounts, String latestEvent) {
        NbtCompound root = new NbtCompound();
        NbtCompound usage = new NbtCompound();
        if (usageCounts != null) {
            usageCounts.forEach((key, value) -> usage.putInt(key == null || key.isBlank() ? "utility" : key, Math.max(0, value)));
        }
        root.put(KEY_USAGE, usage);
        root.putString(KEY_EVENT, latestEvent == null || latestEvent.isBlank() ? "none" : latestEvent);
        root.putInt(KEY_VERSION, NBT_VERSION);
        return root;
    }

    String emitCode(NbtCompound root) {
        int usageSize = root != null && root.contains(KEY_USAGE) ? root.getCompound(KEY_USAGE).getKeys().size() : 0;
        return "utility:codec:usage=" + Math.max(0, usageSize);
    }

    NbtCompound encodeUnified(
        Map<String, Integer> usageCounts,
        String latestEvent,
        Map<String, Integer> sharedResources,
        Map<String, String> systemReports,
        Map<String, Integer> errorCounts
    ) {
        NbtCompound root = encode(usageCounts, latestEvent);
        root.put(KEY_SHARED, encodeIntMap(sharedResources));
        root.put(KEY_SYSTEMS, encodeStringMap(systemReports));
        root.put(KEY_ERRORS, encodeIntMap(errorCounts));
        root.putInt(KEY_VERSION, NBT_VERSION);
        return sanitize(root);
    }

    NbtCompound sanitize(NbtCompound root) {
        NbtCompound safeRoot = root == null ? new NbtCompound() : root.copy();
        if (!safeRoot.contains(KEY_USAGE)) {
            safeRoot.put(KEY_USAGE, new NbtCompound());
        }
        if (!safeRoot.contains(KEY_SHARED)) {
            safeRoot.put(KEY_SHARED, new NbtCompound());
        }
        if (!safeRoot.contains(KEY_SYSTEMS)) {
            safeRoot.put(KEY_SYSTEMS, new NbtCompound());
        }
        if (!safeRoot.contains(KEY_ERRORS)) {
            safeRoot.put(KEY_ERRORS, new NbtCompound());
        }
        if (!safeRoot.contains(KEY_EVENT)) {
            safeRoot.putString(KEY_EVENT, "none");
        }
        int version = safeRoot.contains(KEY_VERSION) ? Math.max(1, safeRoot.getInt(KEY_VERSION)) : NBT_VERSION;
        safeRoot.putInt(KEY_VERSION, version);
        truncateCompound(safeRoot.getCompound(KEY_USAGE));
        truncateCompound(safeRoot.getCompound(KEY_SHARED));
        truncateCompound(safeRoot.getCompound(KEY_SYSTEMS));
        truncateCompound(safeRoot.getCompound(KEY_ERRORS));
        return safeRoot;
    }

    Map<String, Integer> readIntMap(NbtCompound root, String key) {
        if (root == null || key == null || key.isBlank() || !root.contains(key)) {
            return Map.of();
        }
        NbtCompound compound = root.getCompound(key);
        Map<String, Integer> values = new LinkedHashMap<>();
        for (String entryKey : compound.getKeys()) {
            values.put(entryKey, Math.max(0, compound.getInt(entryKey)));
        }
        return Map.copyOf(values);
    }

    Map<String, String> readStringMap(NbtCompound root, String key) {
        if (root == null || key == null || key.isBlank() || !root.contains(key)) {
            return Map.of();
        }
        NbtCompound compound = root.getCompound(key);
        Map<String, String> values = new LinkedHashMap<>();
        for (String entryKey : compound.getKeys()) {
            String value = compound.getString(entryKey);
            values.put(entryKey, value == null || value.isBlank() ? "none" : value);
        }
        return Map.copyOf(values);
    }

    String emitUnifiedCode(NbtCompound root) {
        NbtCompound safeRoot = sanitize(root);
        String latestEvent = safeRoot.getString(KEY_EVENT);
        String utilityReport = safeRoot.getCompound(KEY_SYSTEMS).getString("utility");
        return "utility:codec:usage="
            + safeRoot.getCompound(KEY_USAGE).getKeys().size()
            + ":shared="
            + safeRoot.getCompound(KEY_SHARED).getKeys().size()
            + ":systems="
            + safeRoot.getCompound(KEY_SYSTEMS).getKeys().size()
            + ":errors="
            + safeRoot.getCompound(KEY_ERRORS).getKeys().size()
            + ":event="
            + (latestEvent == null || latestEvent.isBlank() ? "none" : latestEvent)
            + ":utility="
            + extractUtilityStatus(utilityReport)
            + ":version="
            + safeRoot.getInt(KEY_VERSION);
    }

    private String extractUtilityStatus(String utilityReport) {
        if (utilityReport == null || utilityReport.isBlank()) {
            return "none";
        }
        int statusIndex = utilityReport.indexOf(":status=");
        if (statusIndex >= 0) {
            return utilityReport.substring(statusIndex + ":status=".length());
        }
        int separator = utilityReport.indexOf(':');
        if (separator >= 0 && separator + 1 < utilityReport.length()) {
            return utilityReport.substring(separator + 1).replace(':', '/');
        }
        return utilityReport;
    }

    private NbtCompound encodeIntMap(Map<String, Integer> values) {
        NbtCompound compound = new NbtCompound();
        if (values == null || values.isEmpty()) {
            return compound;
        }
        int index = 0;
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            if (index++ >= MAX_SERIALIZED_ENTRIES) {
                break;
            }
            String key = entry.getKey() == null || entry.getKey().isBlank() ? "utility" : entry.getKey();
            compound.putInt(key, Math.max(0, entry.getValue() == null ? 0 : entry.getValue()));
        }
        return compound;
    }

    private NbtCompound encodeStringMap(Map<String, String> values) {
        NbtCompound compound = new NbtCompound();
        if (values == null || values.isEmpty()) {
            return compound;
        }
        int index = 0;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (index++ >= MAX_SERIALIZED_ENTRIES) {
                break;
            }
            String key = entry.getKey() == null || entry.getKey().isBlank() ? "utility" : entry.getKey();
            String value = entry.getValue() == null || entry.getValue().isBlank() ? "none" : entry.getValue();
            compound.putString(key, value);
        }
        return compound;
    }

    private void truncateCompound(NbtCompound compound) {
        if (compound == null) {
            return;
        }
        while (compound.getKeys().size() > MAX_SERIALIZED_ENTRIES) {
            String oldestKey = compound.getKeys().iterator().next();
            compound.remove(oldestKey);
        }
    }
}
