package dev.aicompanion.mod.task.quality;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

public final class QualityDataExporter {
    public static final int EXPORT_VERSION = 1;
    private static final String VERSION_KEY = "Version";
    private static final String SCORES_KEY = "Scores";
    private static final String ALERTS_KEY = "Alerts";

    public NbtCompound exportToNbt(Map<String, Float> scores, List<QualityAlert> alerts) {
        NbtCompound root = new NbtCompound();
        root.putInt(VERSION_KEY, EXPORT_VERSION);

        NbtList scoreList = new NbtList();
        if (scores != null) {
            for (Map.Entry<String, Float> entry : scores.entrySet()) {
                NbtCompound scoreNbt = new NbtCompound();
                scoreNbt.putString("Metric", entry.getKey());
                scoreNbt.putFloat("Score", entry.getValue() == null ? 0.0f : entry.getValue());
                scoreList.add(scoreNbt);
            }
        }
        root.put(SCORES_KEY, scoreList);

        NbtList alertList = new NbtList();
        if (alerts != null) {
            for (QualityAlert alert : alerts) {
                NbtCompound alertNbt = new NbtCompound();
                alertNbt.putString("Metric", alert.metricName());
                alertNbt.putFloat("Score", alert.score());
                alertNbt.putFloat("Threshold", alert.threshold());
                alertNbt.putString("Severity", alert.severity());
                alertNbt.putString("StatusCode", alert.statusCode());
                alertList.add(alertNbt);
            }
        }
        root.put(ALERTS_KEY, alertList);
        return root;
    }
}
