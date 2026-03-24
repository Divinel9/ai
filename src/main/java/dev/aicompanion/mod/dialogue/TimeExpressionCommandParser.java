package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class TimeExpressionCommandParser {
    static final long DELAY_SOON_TICKS = 200L;
    static final String STATUS_PAUSE = "nlu:task:pause";
    static final String STATUS_RESUME = "nlu:task:resume";
    static final long TIME_MORNING_TICKS = 0L;
    static final long TIME_NOON_TICKS = 6000L;
    static final long TIME_EVENING_TICKS = 12000L;
    static final long TIME_NIGHT_TICKS = 13000L;
    static final long TIME_TOLERANCE_TICKS = 500L;
    private static final long FULL_DAY_TICKS = 24000L;
    private static final List<String> TIME_SOON_MARKERS = List.of("조금 후", "좀 있다가", "조금 있다가", "있다가", "좀 이따");
    private static final List<String> TIME_LATER_MARKERS = List.of("나중에", "이따", "뒤에", "여유 있을 때");
    private static final List<String> TIME_NOW_MARKERS = List.of("지금 당장", "지금 해", "지금 바로", "바로 해", "당장 해");
    private static final List<String> TIME_WAIT_MOMENT_MARKERS = List.of("잠깐만", "잠깐", "잠시만", "잠시");
    private static final List<String> TIME_CONTINUE_MARKERS = List.of("계속", "계속 해", "이어서", "다시 이어", "재개");

    public TimeDirective parseTimeExpression(String input) {
        String normalized = normalize(input);
        if (matchesAny(normalized, TIME_SOON_MARKERS) || RegistryLexicon.matchesTimeSoon(normalized)) {
            return new TimeDirective(DELAY_SOON_TICKS, false, false, false);
        }
        if (matchesAny(normalized, TIME_LATER_MARKERS) || RegistryLexicon.matchesTimeLater(normalized)) {
            return new TimeDirective(0L, true, false, false);
        }
        if (matchesAny(normalized, TIME_NOW_MARKERS) || RegistryLexicon.matchesTimeNow(normalized)) {
            return new TimeDirective(0L, false, true, false);
        }
        if (matchesAny(normalized, TIME_WAIT_MOMENT_MARKERS) || RegistryLexicon.matchesTimeWaitMoment(normalized)) {
            return new TimeDirective(0L, false, false, true);
        }
        if (matchesAny(normalized, TIME_CONTINUE_MARKERS) || RegistryLexicon.matchesTimeContinue(normalized)) {
            return new TimeDirective(0L, false, false, false, STATUS_RESUME);
        }
        return new TimeDirective(0L, false, false, false);
    }

    public TimeCommand parseTimeCommand(String playerMessage) {
        String normalized = normalize(playerMessage);
        if (RegistryLexicon.matchesTimeMorning(normalized)) {
            return new TimeCommand(TIME_MORNING_TICKS, "time.morning", normalized);
        }
        if (RegistryLexicon.matchesTimeNoon(normalized)) {
            return new TimeCommand(TIME_NOON_TICKS, "time.noon", normalized);
        }
        if (RegistryLexicon.matchesTimeNight(normalized)) {
            return new TimeCommand(TIME_NIGHT_TICKS, "time.night", normalized);
        }
        if (RegistryLexicon.matchesTimeEvening(normalized)) {
            return new TimeCommand(TIME_EVENING_TICKS, "time.evening", normalized);
        }
        return new TimeCommand(TIME_NOON_TICKS, "time.noon", normalized);
    }

    public boolean shouldWaitForTime(long targetTick, long currentWorldTick) {
        long normalizedCurrent = Math.floorMod(currentWorldTick, FULL_DAY_TICKS);
        long normalizedTarget = Math.floorMod(targetTick, FULL_DAY_TICKS);
        long forwardDistance = Math.floorMod(normalizedTarget - normalizedCurrent, FULL_DAY_TICKS);
        long backwardDistance = Math.floorMod(normalizedCurrent - normalizedTarget, FULL_DAY_TICKS);
        long distance = Math.min(forwardDistance, backwardDistance);
        return distance > TIME_TOLERANCE_TICKS;
    }

    private static boolean matchesAny(String normalized, List<String> markers) {
        if (normalized.isBlank()) {
            return false;
        }
        for (String marker : markers) {
            if (marker != null && !marker.isBlank() && normalized.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String input) {
        if (input == null) {
            return "";
        }
        return input.toLowerCase(Locale.ROOT)
            .replace(",", " ")
            .replace(".", " ")
            .replace("!", " ")
            .replace("?", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    public record TimeDirective(long delayTicks, boolean queueAtEnd, boolean interruptNow, boolean pauseCurrent, String statusCode) {
        public TimeDirective(long delayTicks, boolean queueAtEnd, boolean interruptNow, boolean pauseCurrent) {
            this(delayTicks, queueAtEnd, interruptNow, pauseCurrent, pauseCurrent ? STATUS_PAUSE : "");
        }
    }

    public record TimeCommand(long targetTick, String timeCode, String originalMessage) {
    }
}
