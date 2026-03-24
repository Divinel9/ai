package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Optional;

public final class ConditionalCommandParser {
    static final List<String> CONDITION_MARKERS = RegistryLexicon.getConditionMarkers();
    static final List<String> TIME_CONDITION_MARKERS = RegistryLexicon.getTimeConditionMarkers();
    static final String CONDITION_WEATHER = "condition.weather";
    static final String CONDITION_TIME = "condition.time";
    static final String CONDITION_HEALTH = "condition.health";
    private static final List<String> HEALTH_LOW_MARKERS = List.of("낮", "낮아", "부족", "위험", "없어");
    private static final List<String> HEALTH_HIGH_MARKERS = List.of("높", "가득", "충분", "회복");
    private static final long FULL_DAY_TICKS = 24000L;
    private static final long NIGHT_START_TICKS = 13000L;
    private static final long MORNING_START_TICKS = 0L;
    private static final long NOON_START_TICKS = 6000L;

    public Optional<ConditionalCommand> parseCondition(String input) {
        String normalized = input == null ? "" : input.trim();
        for (String marker : CONDITION_MARKERS) {
            int index = normalized.indexOf(marker);
            if (index > 0) {
                return Optional.of(new ConditionalCommand(normalized.substring(0, index).trim(), normalized.substring(index + marker.length()).trim()));
            }
        }
        return Optional.empty();
    }

    public Optional<ConditionalCommand> parseTimeCondition(String input) {
        String normalized = input == null ? "" : input.trim();
        for (String marker : TIME_CONDITION_MARKERS) {
            if (normalized.startsWith(marker)) {
                return Optional.of(new ConditionalCommand(marker, normalized.substring(marker.length()).trim()));
            }
        }
        return Optional.empty();
    }

    public record ConditionalCommand(String condition, String action) {
    }

    public EvaluatedCondition parseCondition(String playerMessage, boolean typed) {
        Optional<ConditionalCommand> parsed = parseCondition(playerMessage);
        if (parsed.isPresent()) {
            String condition = parsed.get().condition();
            String type = RegistryLexicon.matchesConditionWeather(condition) ? CONDITION_WEATHER
                : RegistryLexicon.matchesConditionTime(condition) ? CONDITION_TIME
                : RegistryLexicon.matchesConditionHealth(condition) ? CONDITION_HEALTH
                : "condition.generic";
            return new EvaluatedCondition(type, condition, parsed.get().action());
        }
        return new EvaluatedCondition("", "", "");
    }

    public boolean evaluateCondition(String conditionType, String conditionValue, Object currentState) {
        String type = conditionType == null ? "" : conditionType;
        String value = conditionValue == null ? "" : conditionValue;
        String state = currentState == null ? "" : currentState.toString().toLowerCase();
        if (CONDITION_WEATHER.equals(type)) {
            return state.contains(value.toLowerCase());
        }
        if (CONDITION_TIME.equals(type)) {
            if (currentState instanceof Number number) {
                long tick = Math.floorMod(number.longValue(), FULL_DAY_TICKS);
                if (RegistryLexicon.matchesConditionValueNight(value)) {
                    return tick >= NIGHT_START_TICKS;
                }
                if (RegistryLexicon.matchesConditionValueMorning(value)) {
                    return tick >= MORNING_START_TICKS && tick < NOON_START_TICKS;
                }
                if (RegistryLexicon.matchesConditionValueNoon(value)) {
                    return tick >= NOON_START_TICKS && tick < NIGHT_START_TICKS;
                }
            }
            return state.contains(value.toLowerCase());
        }
        if (CONDITION_HEALTH.equals(type)) {
            if (currentState instanceof Number number) {
                return isLowHealthCondition(value) ? number.doubleValue() < 0.5D : number.doubleValue() > 0.5D;
            }
            try {
                double current = Double.parseDouble(state);
                return isLowHealthCondition(value) ? current < 0.5D : current > 0.5D;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return !state.isBlank() && state.contains(value.toLowerCase());
    }

    private static boolean isLowHealthCondition(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        if (normalized.isBlank()) {
            return true;
        }
        if (HEALTH_LOW_MARKERS.stream().anyMatch(normalized::contains)) {
            return true;
        }
        if (HEALTH_HIGH_MARKERS.stream().anyMatch(normalized::contains)) {
            return false;
        }
        return normalized.contains("체력") || normalized.contains("health");
    }

    public record EvaluatedCondition(String conditionType, String conditionValue, String action) {
    }
}
