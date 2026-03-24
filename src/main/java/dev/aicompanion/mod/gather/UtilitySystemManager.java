package dev.aicompanion.mod.gather;

final class UtilitySystemManager {
    static final int INIT_ORDER_SIZE = 10;

    String emitCode(String priority, String health, String history, String events) {
        return "utility:system:priority=" + extract(priority, ":top=", "utility")
            + ":score=" + firstNonBlank(extractOrEmpty(priority, ":score="), "0")
            + ":health=" + firstNonBlank(
                extractOrEmpty(health, ":action="),
                extractOrEmpty(health, ":grade="),
                extractOrEmpty(health, ":status="),
                "none"
            )
            + ":queue=" + firstNonBlank(extractOrEmpty(health, ":queue="), "0")
            + ":history=" + firstNonBlank(
                extractOrEmpty(history, ":size="),
                extractOrEmpty(history, ":latest="),
                "none"
            )
            + ":events=" + firstNonBlank(
                extractOrEmpty(events, ":latest="),
                extractOrEmpty(events, ":system="),
                "none"
            );
    }

    String emitCode(String priority, String health, String history, String events, String report, String current) {
        return "utility:system:priority=" + extract(priority, ":top=", "utility")
            + ":score=" + firstNonBlank(extractOrEmpty(priority, ":score="), "0")
            + ":health=" + firstNonBlank(
                extractOrEmpty(health, ":action="),
                extractOrEmpty(health, ":grade="),
                extractOrEmpty(health, ":status="),
                "none"
            )
            + ":queue=" + firstNonBlank(extractOrEmpty(health, ":queue="), "0")
            + ":history=" + firstNonBlank(
                extractOrEmpty(history, ":latest="),
                extractOrEmpty(history, ":size="),
                "none"
            )
            + ":history_tick=" + firstNonBlank(extractOrEmpty(history, ":latest_tick="), "0")
            + ":history_count=" + firstNonBlank(extractOrEmpty(history, ":action_count="), "0")
            + ":events=" + firstNonBlank(
                extractOrEmpty(events, ":latest="),
                extractOrEmpty(events, ":system="),
                "none"
            )
            + ":event_tick=" + firstNonBlank(extractOrEmpty(events, ":latest_tick="), "0")
            + ":event_count=" + firstNonBlank(extractOrEmpty(events, ":event_count="), "0")
            + ":report=" + firstNonBlank(
                extractOrEmpty(report, ":status="),
                report,
                "none"
            )
            + ":current=" + normalizeCurrent(current)
            + ":init_order=" + INIT_ORDER_SIZE;
    }

    private String extract(String source, String marker, String fallback) {
        if (source == null || source.isBlank()) {
            return fallback;
        }
        int idx = source.indexOf(marker);
        if (idx >= 0) {
            String after = source.substring(idx + marker.length());
            int endIdx = after.indexOf(':');
            return endIdx >= 0 ? after.substring(0, endIdx) : after;
        }
        return fallback;
    }

    private String extractOrEmpty(String source, String marker) {
        return extract(source, marker, "");
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String normalizeCurrent(String current) {
        if (current == null || current.isBlank()) {
            return "none";
        }
        return current.replace(':', '/');
    }
}
