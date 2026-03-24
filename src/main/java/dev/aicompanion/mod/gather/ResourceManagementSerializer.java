package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

final class ResourceManagementSerializer {
    static final String RESOURCE_NBT_KEY = "resource_management";
    static final int RESOURCE_NBT_VERSION = 1;
    private static final String VERSION_KEY = "version";
    private static final String CHESTS_KEY = "chests";
    private static final String RESERVED_KEY = "reserved";
    private static final String USAGE_KEY = "usage";

    private Map<String, Integer> chestCategoryCounts = Map.of();
    private Map<String, Integer> reservedCounts = Map.of();
    private Map<String, Integer> usageCounts = Map.of();

    void capture(Map<String, Integer> chestCategoryCounts, Map<String, Integer> reservedCounts, Map<String, Integer> usageCounts) {
        this.chestCategoryCounts = copyOf(chestCategoryCounts);
        this.reservedCounts = copyOf(reservedCounts);
        this.usageCounts = copyOf(usageCounts);
    }

    void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound root = new NbtCompound();
        root.putInt(VERSION_KEY, RESOURCE_NBT_VERSION);
        root.put(CHESTS_KEY, writeMap(this.chestCategoryCounts));
        root.put(RESERVED_KEY, writeMap(this.reservedCounts));
        root.put(USAGE_KEY, writeMap(this.usageCounts));
        nbt.put(RESOURCE_NBT_KEY, root);
    }

    void readNbt(NbtCompound nbt) {
        if (nbt == null || !nbt.contains(RESOURCE_NBT_KEY)) {
            this.chestCategoryCounts = Map.of();
            this.reservedCounts = Map.of();
            this.usageCounts = Map.of();
            return;
        }
        NbtCompound root = nbt.getCompound(RESOURCE_NBT_KEY);
        this.chestCategoryCounts = readMap(root.getCompound(CHESTS_KEY));
        this.reservedCounts = readMap(root.getCompound(RESERVED_KEY));
        this.usageCounts = readMap(root.getCompound(USAGE_KEY));
    }

    String summaryCode() {
        return "gather:resource_serializer:version=" + RESOURCE_NBT_VERSION
            + ":categories=" + this.chestCategoryCounts.size()
            + ":reserved=" + this.reservedCounts.values().stream().mapToInt(Integer::intValue).sum()
            + ":usage=" + this.usageCounts.values().stream().mapToInt(Integer::intValue).sum();
    }

    Map<String, Integer> snapshotChestCategoryCounts() {
        return this.chestCategoryCounts;
    }

    Map<String, Integer> snapshotReservedCounts() {
        return this.reservedCounts;
    }

    Map<String, Integer> snapshotUsageCounts() {
        return this.usageCounts;
    }

    private static NbtCompound writeMap(Map<String, Integer> values) {
        NbtCompound compound = new NbtCompound();
        copyOf(values).forEach(compound::putInt);
        return compound;
    }

    private static Map<String, Integer> readMap(NbtCompound compound) {
        Map<String, Integer> values = new LinkedHashMap<>();
        for (String key : compound.getKeys()) {
            values.put(key, compound.getInt(key));
        }
        return Map.copyOf(values);
    }

    private static Map<String, Integer> copyOf(Map<String, Integer> source) {
        Map<String, Integer> safe = new LinkedHashMap<>();
        if (source != null) {
            source.forEach((key, value) -> {
                if (key != null && !key.isBlank() && value != null) {
                    safe.put(key, Math.max(0, value));
                }
            });
        }
        return Map.copyOf(safe);
    }
}
