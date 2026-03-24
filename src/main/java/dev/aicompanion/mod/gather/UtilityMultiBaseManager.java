package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class UtilityMultiBaseManager {
    record BaseRecord(String name, BlockPos pos, String baseType) {}

    private final Map<String, BaseRecord> bases = new LinkedHashMap<>();

    void registerBase(String name, BlockPos pos, String baseType) {
        String key = normalize(name);
        bases.put(key, new BaseRecord(key, pos == null ? BlockPos.ORIGIN : pos, normalize(baseType)));
    }

    String getClosestBase(BlockPos current, Map<String, BlockPos> externalBases) {
        Map<String, BlockPos> candidates = new LinkedHashMap<>();
        bases.values().forEach(record -> candidates.put(record.name(), record.pos()));
        if (externalBases != null) {
            candidates.putAll(externalBases);
        }
        BlockPos origin = current == null ? BlockPos.ORIGIN : current;
        return candidates.entrySet().stream()
            .min(Comparator.comparingDouble(entry -> origin.getSquaredDistance(entry.getValue())))
            .map(Map.Entry::getKey)
            .map(this::normalize)
            .orElse("home");
    }

    int getBaseCount() {
        return bases.size();
    }

    String getBaseType(String name) {
        return bases.getOrDefault(normalize(name), new BaseRecord("home", BlockPos.ORIGIN, "main")).baseType();
    }

    boolean shouldEstablishNewBase(int distance, String reason) {
        return Math.max(0, distance) >= 400 || normalize(reason).contains("danger") || normalize(reason).contains("resource");
    }

    String emitCode(int basesCount, String nearest) {
        return "survival:base:count=" + Math.max(0, basesCount) + ":nearest=" + normalize(nearest);
    }

    String recommend(String taskType, Map<String, Integer> baseScores) {
        Map<String, Integer> scores = baseScores == null ? Map.of() : baseScores;
        return scores.entrySet().stream()
            .max(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse("home");
    }

    String emitCode(String taskType, String recommendedBase) {
        return "survival:base:task=" + normalize(taskType) + ":recommended=" + normalize(recommendedBase);
    }

    String emitCode(String taskType, String recommendedBase, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:base:task=" + normalize(taskType)
            + ":recommended=" + normalize(recommendedBase)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + baseMode(normalizedContext)
            + ":focus=" + baseFocus(normalizedContext, recommendedBase);
    }

    private String baseMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "retreat";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "route";
    }

    private String baseFocus(String context, String recommendedBase) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "return", "origin", "safe")) {
            return "return";
        }
        return normalize(recommendedBase);
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "home" : value.toLowerCase(Locale.ROOT);
    }
}
