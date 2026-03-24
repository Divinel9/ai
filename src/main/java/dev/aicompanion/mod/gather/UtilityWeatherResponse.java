package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityWeatherResponse {
    String getWeatherAction(String weather) {
        String normalized = normalize(weather);
        return switch (normalized) {
            case "thunder" -> "shelter";
            case "rain" -> "indoor_work";
            default -> "continue";
        };
    }

    String emitCode(String weather) {
        return "utility:weather:action=" + getWeatherAction(weather) + ":weather=" + normalize(weather);
    }

    String emitCode(String weather, String context, int failureCount) {
        String action = getWeatherAction(weather);
        String normalizedContext = normalize(context);
        return "utility:weather:action=" + action
            + ":weather=" + normalize(weather)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + weatherMode(action, normalizedContext)
            + ":focus=" + weatherFocus(normalizedContext);
    }

    private String weatherMode(String action, String context) {
        if ("shelter".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "shelter";
        }
        if (containsAny(context, "sleep", "night", "phantom")) {
            return "night";
        }
        return "continue".equals(action) ? "steady" : "adjust";
    }

    private String weatherFocus(String context) {
        if (containsAny(context, "sleep", "night", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "weather";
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

    private String normalize(String weather) {
        return weather == null || weather.isBlank() ? "clear" : weather.toLowerCase(Locale.ROOT);
    }
}
