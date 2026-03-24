package dev.aicompanion.mod.gather;

import java.util.Locale;

final class WeatherResponseController {
    String respond(String weather, boolean hasIndoorTask) {
        String normalized = normalize(weather);
        if ("thunder".equals(normalized)) {
            return "shelter";
        }
        if ("rain".equals(normalized) && !hasIndoorTask) {
            return "switch_indoor";
        }
        return "continue";
    }

    boolean isDangerous(String weather) {
        return "thunder".equals(normalize(weather));
    }

    String emitCode(String weather, String response) {
        return "utility:weather:action=" + (response == null || response.isBlank() ? "continue" : response.toLowerCase(Locale.ROOT))
            + ":weather=" + normalize(weather);
    }

    private String normalize(String weather) {
        return weather == null || weather.isBlank() ? "clear" : weather.toLowerCase(Locale.ROOT);
    }
}
