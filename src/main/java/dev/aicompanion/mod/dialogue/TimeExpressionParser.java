package dev.aicompanion.mod.dialogue;

import java.util.Locale;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeExpressionParser {
    private static final Pattern NUMERIC_SECONDS = Pattern.compile("(\\d+)\\s*초");
    private static final Pattern NUMERIC_MINUTES = Pattern.compile("(\\d+)\\s*분");
    private static final long TICKS_PER_SECOND = 20L;
    private static final long TICKS_PER_MINUTE = 1200L;

    private TimeExpressionParser() {
    }

    public static OptionalLong parseDurationTicks(String text) {
        String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return OptionalLong.empty();
        Matcher minuteMatcher = NUMERIC_MINUTES.matcher(normalized);
        if (minuteMatcher.find()) {
            return OptionalLong.of(Long.parseLong(minuteMatcher.group(1)) * TICKS_PER_MINUTE);
        }
        Matcher secondMatcher = NUMERIC_SECONDS.matcher(normalized);
        if (secondMatcher.find()) {
            return OptionalLong.of(Long.parseLong(secondMatcher.group(1)) * TICKS_PER_SECOND);
        }
        if (RegistryLexicon.matchesBriefDuration(normalized)) return OptionalLong.of(100L);
        if (RegistryLexicon.matchesContinuousDuration(normalized)) return OptionalLong.of(6000L);
        if (RegistryLexicon.matchesSmallDuration(normalized)) return OptionalLong.of(200L);
        if (RegistryLexicon.matchesLongDuration(normalized)) return OptionalLong.of(12000L);
        return OptionalLong.empty();
    }
}
