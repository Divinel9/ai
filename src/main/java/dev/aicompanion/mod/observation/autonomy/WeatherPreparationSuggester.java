package dev.aicompanion.mod.observation.autonomy;

import java.util.Locale;
import java.util.Optional;

public final class WeatherPreparationSuggester {
    public Optional<String> suggest(String weather, boolean hasRoof) {
        if (!needsShelter(weather) || hasRoof) {
            return Optional.empty();
        }
        return Optional.of("suggestion:weather_shelter:" + (weather == null ? "clear" : weather.toLowerCase(Locale.ROOT)));
    }

    public boolean needsShelter(String weather) {
        String normalized = weather == null ? "" : weather.toLowerCase(Locale.ROOT);
        return normalized.equals("rain") || normalized.equals("snow") || normalized.equals("thunder") || normalized.equals("storm");
    }

    public String suggest(String upcomingWeather, boolean hasShelter, boolean hasBed, int foodCount) {
        String normalized = upcomingWeather == null ? "clear" : upcomingWeather.toLowerCase(Locale.ROOT);
        String action = needsShelter(normalized) && !hasShelter
            ? "seek_shelter"
            : (!hasBed && normalized.equals("thunder"))
                ? "prepare_bed"
                : (foodCount < 4 ? "stock_food" : "continue");
        return "observation:weather_prepare:weather=" + normalized + ":priority=" + getPriority(normalized) + ":action=" + action;
    }

    public String getPriority(String weather) {
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        if (normalized.equals("thunder") || normalized.equals("storm")) {
            return "high";
        }
        if (normalized.equals("rain") || normalized.equals("snow")) {
            return "medium";
        }
        return "low";
    }

    public String getPreparationChecklist(String weather) {
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        String checklist = switch (normalized) {
            case "thunder", "storm" -> "shelter,bed,food";
            case "rain", "snow" -> "roof,food";
            default -> "none";
        };
        return "observation:weather_checklist:items=" + checklist;
    }
}
