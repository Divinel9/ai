package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import net.minecraft.util.math.BlockPos;

final class UtilitySignManager {
    static final int SIGN_MAX_LINES = 4;
    private final Map<String, String> signsByPos = new LinkedHashMap<>();

    String readSign(String text) {
        return sanitize(text);
    }

    String categorize(String text) {
        String normalized = sanitize(text);
        if (normalized.contains("warn") || normalized.contains("danger")) {
            return "warning";
        }
        if (normalized.contains("home") || normalized.contains("mine") || normalized.contains("farm")) {
            return "waypoint";
        }
        if (normalized.contains("info")) {
            return "info";
        }
        return "label";
    }

    void recordSign(BlockPos pos, String text, String category) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        signsByPos.put(target.getX() + "," + target.getY() + "," + target.getZ(), categorize(category + "_" + text));
    }

    List<BlockPos> getSignsNearby(BlockPos center, int radius, List<BlockPos> signPositions) {
        BlockPos origin = center == null ? BlockPos.ORIGIN : center;
        int safeRadius = Math.max(0, radius);
        return signPositions == null ? List.of() : signPositions.stream()
            .filter(pos -> pos != null && pos.getSquaredDistance(origin) <= (double) safeRadius * (double) safeRadius)
            .toList();
    }

    String emitCode(String category, int total) {
        return "utility:sign:category=" + sanitize(category) + ":total=" + Math.max(0, total);
    }

    String emitCode(BlockPos pos, String text) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return "utility:sign:pos=" + target.getX() + "," + target.getY() + "," + target.getZ() + ":text=" + sanitize(text);
    }

    String emitCode(BlockPos pos, String text, String context, int failureCount) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String normalizedContext = sanitize(context);
        return "utility:sign:pos=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":text=" + sanitize(text)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + signMode(normalizedContext)
            + ":focus=" + signFocus(normalizedContext);
    }

    String planSignContent(BlockPos signPos, java.util.List<String> lines) {
        BlockPos target = signPos == null ? BlockPos.ORIGIN : signPos;
        java.util.List<String> safeLines = lines == null ? java.util.List.of() : lines.stream().limit(SIGN_MAX_LINES).map(this::sanitize).toList();
        String first = safeLines.isEmpty() ? "empty" : safeLines.getFirst();
        return "utility:sign_plan:pos=" + target.getX() + "," + target.getY() + "," + target.getZ() + ":lines=" + safeLines.size() + ":first=" + first;
    }

    private String signMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "warning";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "update";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "waypoint";
        }
        return "label";
    }

    private String signFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        if (containsAny(context, "redstone", "bell", "jukebox", "toggle")) {
            return "interaction";
        }
        return "navigation";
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

    private String sanitize(String text) {
        if (text == null || text.isBlank()) {
            return "empty";
        }
        String normalized = text.replace(':', '_').replace(' ', '_').toLowerCase(Locale.ROOT);
        return normalized.length() > 24 ? normalized.substring(0, 24) : normalized;
    }
}
