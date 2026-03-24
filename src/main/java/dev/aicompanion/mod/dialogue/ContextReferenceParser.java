package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class ContextReferenceParser {
    static final List<String> REPEAT_MARKERS = List.of(
        "그거 더",
        "그거 더 해",
        "또 해",
        "이어서",
        "이어서 해",
        "계속해",
        "계속 해",
        "아까 하던",
        "방금 하던"
    );
    static final List<String> LOCATION_MARKERS = List.of("그곳", "거기", "아까", "그 위치", "저 위치", "이 위치", "그 자리", "그쪽", "저쪽");
    static final List<String> RETRY_MARKERS = List.of("다시", "다시 해", "재시도", "한 번 더", "다시 해봐", "다시 한번", "한번 더");
    private static final String EXTRA_REPEAT_WORD = "계속";

    public Optional<String> resolveReference(String input, String lastAction) {
        String normalized = normalize(input);
        if (containsRepeatReference(normalized) && lastAction != null && !lastAction.isBlank()) {
            return Optional.of(lastAction);
        }
        return Optional.empty();
    }

    public Optional<BlockPos> resolveLocationReference(String input, BlockPos lastPos) {
        String normalized = normalize(input);
        if (containsLocationReference(normalized) && lastPos != null) {
            return Optional.of(lastPos);
        }
        return Optional.empty();
    }

    public Optional<String> resolveRetry(String input, String lastFailedAction) {
        String normalized = normalize(input);
        if (containsRetryReference(normalized) && lastFailedAction != null && !lastFailedAction.isBlank()) {
            return Optional.of(lastFailedAction);
        }
        return Optional.empty();
    }

    public boolean hasLocationReference(String input) {
        return containsLocationReference(normalize(input));
    }

    public boolean hasRepeatReference(String input) {
        return containsRepeatReference(normalize(input));
    }

    public boolean hasRetryReference(String input) {
        return containsRetryReference(normalize(input));
    }

    private static boolean containsRepeatReference(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return false;
        }
        if (REPEAT_MARKERS.stream().anyMatch(normalized::contains)) {
            return true;
        }
        return normalized.contains(EXTRA_REPEAT_WORD)
            && (normalized.contains("그거") || normalized.contains("하던") || normalized.contains("이어"));
    }

    private static boolean containsLocationReference(String normalized) {
        return normalized != null
            && !normalized.isBlank()
            && LOCATION_MARKERS.stream().anyMatch(normalized::contains);
    }

    private static boolean containsRetryReference(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return false;
        }
        if (RETRY_MARKERS.stream().anyMatch(normalized::contains)) {
            return true;
        }
        return normalized.startsWith("다시 ")
            || normalized.endsWith(" 다시")
            || normalized.contains("실패했으면 다시");
    }

    private static String normalize(String input) {
        return input == null ? "" : input.trim().replaceAll("\\s+", " ");
    }
}
