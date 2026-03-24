package dev.aicompanion.mod.task.quality;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class QualitySystemSerializer {
    public static final int SERIALIZER_VERSION = 1;
    private static final String VERSION_KEY = "Version";
    private static final String BASELINE_KEY = "Baseline";

    public NbtCompound serialize(QualityScoreAggregator aggregator, PerformanceBaseline baseline) {
        NbtCompound root = new NbtCompound();
        root.putInt(VERSION_KEY, SERIALIZER_VERSION);
        NbtList baselineList = new NbtList();
        if (baseline != null) {
            for (Map.Entry<String, Float> entry : baseline.getBaseline().entrySet()) {
                NbtCompound metricNbt = new NbtCompound();
                metricNbt.putString("Metric", entry.getKey());
                metricNbt.putFloat("Value", entry.getValue());
                baselineList.add(metricNbt);
            }
        }
        root.put(BASELINE_KEY, baselineList);
        return root;
    }

    public void deserialize(NbtCompound nbt, QualityScoreAggregator aggregator, PerformanceBaseline baseline) {
        if (nbt == null || baseline == null || !nbt.contains(BASELINE_KEY)) {
            return;
        }
        NbtList baselineList = nbt.getList(BASELINE_KEY, NbtElement.COMPOUND_TYPE);
        Map<String, Float> restored = new LinkedHashMap<>();
        for (int index = 0; index < baselineList.size(); index++) {
            NbtCompound metricNbt = baselineList.getCompound(index);
            restored.put(metricNbt.getString("Metric"), metricNbt.getFloat("Value"));
        }
        baseline.establishBaseline(restored);
    }
}
