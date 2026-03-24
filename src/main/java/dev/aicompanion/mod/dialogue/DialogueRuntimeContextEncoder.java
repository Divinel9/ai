package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class DialogueRuntimeContextEncoder {
    private DialogueRuntimeContextEncoder() {
    }

    static JsonObject buildRuntimeContext(List<String> contextCodes) {
        if (contextCodes == null || contextCodes.isEmpty()) {
            return new JsonObject();
        }
        JsonObject runtime = new JsonObject();
        JsonArray summary = new JsonArray();
        JsonObject memory = createContextBucket();
        JsonObject observation = createContextBucket();
        JsonObject discovery = createContextBucket();
        JsonObject learning = createContextBucket();
        JsonObject autonomy = createContextBucket();
        JsonObject routine = createContextBucket();
        JsonObject goals = createContextBucket();
        JsonObject systems = createContextBucket();
        for (String rawCode : contextCodes) {
            String code = rawCode == null ? "" : rawCode.trim();
            if (code.isBlank()) {
                continue;
            }
            summary.add(code);
            if (code.startsWith("memory:")) {
                applyMemoryContext(memory, code);
            } else if (code.startsWith("observation:")) {
                applyObservationContext(observation, code);
            } else if (code.startsWith("discovery:") || code.startsWith("discovery_report:")) {
                applyDiscoveryContext(discovery, code);
            } else if (code.startsWith("learning:")) {
                applyLearningContext(learning, code);
            } else if (code.startsWith("autonomy:")) {
                applyAutonomyContext(autonomy, code);
            } else if (code.startsWith("routine:")) {
                applyRoutineContext(routine, code);
            } else if (code.startsWith("goal:") || code.startsWith("active_goals:")) {
                applyGoalContext(goals, code);
            } else if (isSystemContext(code)) {
                applySystemContext(systems, code);
            } else {
                appendContextEntry(memory, code);
            }
        }
        if (summary.size() > 0) {
            runtime.add("summary", summary);
        }
        addContextBucket(runtime, "memory", memory);
        addContextBucket(runtime, "observation", observation);
        addContextBucket(runtime, "discovery", discovery);
        addContextBucket(runtime, "learning", learning);
        addContextBucket(runtime, "autonomy", autonomy);
        addContextBucket(runtime, "routine", routine);
        addContextBucket(runtime, "goals", goals);
        addContextBucket(runtime, "systems", systems);
        return runtime;
    }

    static String summarizeRuntimeContext(List<String> contextCodes) {
        if (contextCodes == null || contextCodes.isEmpty()) {
            return "";
        }
        return contextCodes.stream()
            .filter(code -> code != null && !code.isBlank())
            .limit(8)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static JsonObject createContextBucket() {
        JsonObject bucket = new JsonObject();
        bucket.add("entries", new JsonArray());
        return bucket;
    }

    private static void addContextBucket(JsonObject runtime, String key, JsonObject bucket) {
        if (runtime == null || key == null || key.isBlank() || bucket == null) {
            return;
        }
        if (bucket.has("entries") && bucket.getAsJsonArray("entries").size() > 0) {
            runtime.add(key, bucket);
        }
    }

    private static void appendContextEntry(JsonObject bucket, String code) {
        if (bucket == null || code == null || code.isBlank()) {
            return;
        }
        bucket.getAsJsonArray("entries").add(code);
    }

    private static void applyMemoryContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        if (!bucket.has("latest")) {
            bucket.addProperty("latest", code);
        }
    }

    private static void applyObservationContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        String subtype = segmentAt(code, 1);
        if (!subtype.isBlank()) {
            putIfAbsent(bucket, "subtype", subtype);
        }
        if ("report".equals(subtype)) {
            putIfAbsent(bucket, "type", tokenValue(code, "type"));
            putIfAbsent(bucket, "channel", tokenValue(code, "channel"));
            putIfAbsent(bucket, "tone", tokenValue(code, "tone"));
            putIfAbsent(bucket, "trend", tokenValue(code, "trend"));
            putIfAbsent(bucket, "urgency", tokenValue(code, "urgency"));
        } else {
            putIfAbsent(bucket, "surface", subtype);
            putIfAbsent(bucket, "level", tokenValue(code, "level"));
            putIfAbsent(bucket, "reason", tokenValue(code, "reason"));
            putIfAbsent(bucket, "severity", tokenValue(code, "severity"));
            putIfAbsent(bucket, "weather", tokenValue(code, "weather"));
            putIfAbsent(bucket, "phase", tokenValue(code, "phase"));
            putIfAbsent(bucket, "filter", tokenValue(code, "filter"));
            putIfAbsent(bucket, "count", tokenValue(code, "count"));
            putIfAbsent(bucket, "top", tokenValue(code, "top"));
            putIfAbsent(bucket, "retreat", tokenValue(code, "retreat"));
            putIfAbsent(bucket, "path_score", tokenValue(code, "path_score"));
        }
    }

    private static void applyDiscoveryContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        if (code.startsWith("discovery_report:")) {
            putIfAbsent(bucket, "subtype", "report");
            mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
            return;
        }
        String subtype = segmentAt(code, 1);
        if (!subtype.isBlank()) {
            putIfAbsent(bucket, "subtype", subtype);
        }
        String rawValue = segmentAt(code, 2);
        if (!rawValue.isBlank() && !rawValue.contains("=")) {
            if ("followup".equals(subtype) || "share".equals(subtype) || "danger".equals(subtype) || "avoid".equals(subtype)) {
                putIfAbsent(bucket, "action", rawValue);
            } else {
                putIfAbsent(bucket, "target", rawValue);
            }
        }
        mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 2));
    }

    private static void applyLearningContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        String subtype = segmentAt(code, 1);
        if (!subtype.isBlank() && !subtype.contains("=")) {
            putIfAbsent(bucket, "subtype", subtype);
        }
        String rawValue = segmentAt(code, 2);
        if (!rawValue.isBlank() && !rawValue.contains("=")) {
            putIfAbsent(bucket, "value", rawValue);
        }
        mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
    }

    private static void applyAutonomyContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        String subtype = segmentAt(code, 1);
        if (!subtype.isBlank() && !subtype.contains("=")) {
            putIfAbsent(bucket, "subtype", subtype);
        }
        if (code.startsWith("autonomy:decision=")) {
            putIfAbsent(bucket, "decision", code.substring("autonomy:decision=".length()));
            return;
        }
        if (code.startsWith("autonomy:directive=")) {
            putIfAbsent(bucket, "directive", code.substring("autonomy:directive=".length()));
            return;
        }
        if (code.startsWith("autonomy:reason=")) {
            putIfAbsent(bucket, "reason", code.substring("autonomy:reason=".length()));
            return;
        }
        mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 2));
    }

    private static void applyRoutineContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        if (code.startsWith("routine:phase=")) {
            putIfAbsent(bucket, "subtype", "state");
            mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
            return;
        }
        String subtype = segmentAt(code, 1);
        if (!subtype.isBlank() && !subtype.contains("=")) {
            putIfAbsent(bucket, "subtype", subtype);
        }
        mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
        mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 2));
    }

    private static void applyGoalContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        String normalized = code.startsWith("active_goals:") ? "goal:active:" + code.substring("active_goals:".length()) : code;
        String subtype = segmentAt(normalized, 1);
        if (!subtype.isBlank() && !subtype.contains("=")) {
            putIfAbsent(bucket, "subtype", subtype);
        }
        if (normalized.startsWith("goal:progress:")) {
            putIfAbsent(bucket, "target", segmentAt(normalized, 2));
            putIfAbsent(bucket, "progress_raw", segmentAt(normalized, 3));
        }
        mergeKeyValueTokens(bucket, tokenizeKeyValues(normalized, 1));
        mergeKeyValueTokens(bucket, tokenizeKeyValues(normalized, 2));
    }

    private static void applySystemContext(JsonObject bucket, String code) {
        appendContextEntry(bucket, code);
        String root = segmentAt(code, 0);
        if (!root.isBlank()) {
            putIfAbsent(bucket, "domain", root);
        }
        if (code.startsWith("gather[target=")) {
            putIfAbsent(bucket, "report", code);
            putIfAbsent(bucket, "target", bracketValue(code, "target"));
            putIfAbsent(bucket, "priority", bracketValue(code, "priority"));
            putIfAbsent(bucket, "system_health", bracketValue(code, "system_health"));
            putIfAbsent(bucket, "system_event", bracketValue(code, "system_event"));
            return;
        }
        if (code.startsWith("gather:integrated")) {
            mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
            return;
        }
        if (code.startsWith("gather:priority:")) {
            putIfAbsent(bucket, "priority", tokenValue(code, "focus"));
            mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
            return;
        }
        if (code.startsWith("gather:systems:health=")) {
            putIfAbsent(bucket, "health", tokenValue(code, "health"));
            mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
            return;
        }
        mergeKeyValueTokens(bucket, tokenizeKeyValues(code, 1));
    }

    private static boolean isSystemContext(String code) {
        return code.startsWith("gather:")
            || code.startsWith("gather[")
            || code.startsWith("farm:")
            || code.startsWith("animal:")
            || code.startsWith("trade:")
            || code.startsWith("utility:")
            || code.startsWith("survival:");
    }

    private static String bracketValue(String code, String key) {
        if (code == null || code.isBlank() || key == null || key.isBlank()) {
            return "";
        }
        String marker = key + "=";
        int start = code.indexOf(marker);
        if (start < 0) {
            return "";
        }
        start += marker.length();
        int end = code.indexOf(',', start);
        int close = code.indexOf(']', start);
        if (end < 0 || (close >= 0 && close < end)) {
            end = close;
        }
        if (end < 0) {
            end = code.length();
        }
        return code.substring(start, end).trim();
    }

    private static void mergeKeyValueTokens(JsonObject bucket, Map<String, String> tokens) {
        for (Map.Entry<String, String> entry : tokens.entrySet()) {
            putIfAbsent(bucket, entry.getKey(), entry.getValue());
        }
    }

    private static Map<String, String> tokenizeKeyValues(String code, int startSegment) {
        Map<String, String> tokens = new LinkedHashMap<>();
        if (code == null || code.isBlank()) {
            return tokens;
        }
        String[] segments = code.split(":");
        for (int i = Math.max(0, startSegment); i < segments.length; i++) {
            String segment = segments[i];
            int separator = segment.indexOf('=');
            if (separator <= 0 || separator >= segment.length() - 1) {
                continue;
            }
            String key = segment.substring(0, separator).trim();
            String value = segment.substring(separator + 1).trim();
            if (key.isBlank() || value.isBlank()) {
                continue;
            }
            tokens.putIfAbsent(key, value);
        }
        return tokens;
    }

    private static void putIfAbsent(JsonObject target, String key, String value) {
        if (target == null || key == null || key.isBlank() || value == null || value.isBlank() || target.has(key)) {
            return;
        }
        target.addProperty(key, value);
    }

    private static String tokenValue(String code, String key) {
        return tokenizeKeyValues(code, 2).getOrDefault(key, "");
    }

    private static String segmentAt(String code, int index) {
        if (code == null || code.isBlank() || index < 0) {
            return "";
        }
        String[] segments = code.split(":");
        if (index >= segments.length) {
            return "";
        }
        return segments[index] == null ? "" : segments[index].trim();
    }
}
