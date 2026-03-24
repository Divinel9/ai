package dev.aicompanion.mod.observation.sharing;

import java.util.List;

public final class ObservationSharer {
    public static final int SHARE_COOLDOWN = 100;
    public static final int MAX_SHARED_OBSERVATIONS = 10;

    public String share(String observationType, String details) {
        String type = observationType == null || observationType.isBlank() ? "unknown" : observationType;
        String payload = details == null || details.isBlank() ? "none" : details;
        return "observation:shared:type=" + type + ":details=" + payload;
    }

    public boolean canShare(long currentTick, long lastShareTick) {
        return currentTick - lastShareTick >= SHARE_COOLDOWN;
    }

    public String getSummaryJson(List<String> recentObservations) {
        List<String> values = recentObservations == null ? List.of() : recentObservations.stream()
            .filter(value -> value != null && !value.isBlank())
            .limit(MAX_SHARED_OBSERVATIONS)
            .toList();
        StringBuilder builder = new StringBuilder();
        builder.append("{\"observations\":[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append('"').append(escape(values.get(i))).append('"');
        }
        builder.append("],\"count\":").append(values.size()).append('}');
        return builder.toString();
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
