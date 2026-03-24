package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 모호한 명령 해석기.
 * "그거 캐줘" → 컨텍스트에서 "그거" 해석.
 * "저기 가줘" → 플레이어 시선 방향에서 "저기" 해석.
 * "아까 그거" → 대화 기록에서 해석.
 * 진짜 모호하면 명확화 질문 생성.
 */
public final class AmbiguityResolver {
    public static final String STATUS_AMBIGUITY = "dialogue:ambiguity";
    public static final int MAX_CONTEXT_ENTRIES = 20;

    private static final List<String> PRONOUN_MARKERS = List.of(
        "그거", "이거", "저거", "그것", "이것", "저것",
        "거기", "여기", "저기", "that", "this", "there", "it"
    );
    private static final List<String> PAST_REFERENCE_MARKERS = List.of(
        "아까", "전에", "방금", "earlier", "before", "just now"
    );
    private static final List<String> DIRECTION_MARKERS = List.of(
        "저기", "저쪽", "앞에", "뒤에", "왼쪽", "오른쪽",
        "over there", "ahead", "behind", "left", "right"
    );

    private final Deque<ContextEntry> contextHistory = new ArrayDeque<>();

    public void addContext(String subject, String action, long gameTick) {
        try {
            String subj = subject == null ? "" : subject.trim();
            String act = action == null ? "" : action.trim();
            if (subj.isBlank() && act.isBlank()) return;
            this.contextHistory.addLast(new ContextEntry(subj, act, gameTick));
            while (this.contextHistory.size() > MAX_CONTEXT_ENTRIES) {
                this.contextHistory.removeFirst();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AmbiguityResolver: addContext failed", e);
        }
    }

    public boolean isAmbiguous(String input) {
        try {
            String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
            return containsAny(normalized, PRONOUN_MARKERS)
                || containsAny(normalized, PAST_REFERENCE_MARKERS)
                || containsAny(normalized, DIRECTION_MARKERS);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AmbiguityResolver: isAmbiguous failed", e);
            return false;
        }
    }

    public Optional<String> resolveFromContext(String input) {
        try {
            String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
            if (!isAmbiguous(normalized)) {
                return Optional.empty();
            }

            if (containsAny(normalized, PAST_REFERENCE_MARKERS)) {
                return resolveFromHistory();
            }

            if (containsAny(normalized, PRONOUN_MARKERS)) {
                return resolvePronouns();
            }

            return Optional.empty();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AmbiguityResolver: resolveFromContext failed", e);
            return Optional.empty();
        }
    }

    public String resolveDirection(String input, double playerYaw) {
        try {
            String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
            if (normalized.contains("앞") || normalized.contains("ahead")) {
                return "forward (yaw=" + String.format("%.0f", playerYaw) + ")";
            }
            if (normalized.contains("뒤") || normalized.contains("behind")) {
                return "backward (yaw=" + String.format("%.0f", (playerYaw + 180) % 360) + ")";
            }
            if (normalized.contains("왼") || normalized.contains("left")) {
                return "left (yaw=" + String.format("%.0f", (playerYaw - 90 + 360) % 360) + ")";
            }
            if (normalized.contains("오른") || normalized.contains("right")) {
                return "right (yaw=" + String.format("%.0f", (playerYaw + 90) % 360) + ")";
            }
            return STATUS_AMBIGUITY + ":direction:unresolved";
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AmbiguityResolver: resolveDirection failed", e);
            return STATUS_AMBIGUITY + ":direction:error";
        }
    }

    public String askClarification(String input) {
        try {
            String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
            if (containsAny(normalized, PRONOUN_MARKERS)) {
                return "뭘 말하는 거야? 좀 더 구체적으로 말해줘.";
            }
            if (containsAny(normalized, DIRECTION_MARKERS)) {
                return "어디를 말하는 거야? 방향을 알려줘.";
            }
            if (containsAny(normalized, PAST_REFERENCE_MARKERS)) {
                return "아까 어떤 거? 다시 말해줘.";
            }
            return "잘 모르겠어, 다시 말해줄래?";
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AmbiguityResolver: askClarification failed", e);
            return STATUS_AMBIGUITY + ":clarify:error";
        }
    }

    public int contextCount() {
        return this.contextHistory.size();
    }

    private Optional<String> resolveFromHistory() {
        if (this.contextHistory.isEmpty()) {
            return Optional.empty();
        }
        ContextEntry last = this.contextHistory.peekLast();
        if (last == null || last.subject().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(last.subject());
    }

    private Optional<String> resolvePronouns() {
        if (this.contextHistory.isEmpty()) {
            return Optional.empty();
        }
        ContextEntry last = this.contextHistory.peekLast();
        if (last == null || last.subject().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(last.subject());
    }

    private boolean containsAny(String text, List<String> markers) {
        return markers.stream().anyMatch(text::contains);
    }

    private record ContextEntry(String subject, String action, long gameTick) {
    }
}
