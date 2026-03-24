package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * 응답 다양성 관리자.
 * 최근 응답(20개)을 추적하고, 정확한 중복을 차단하며,
 * 문장 구조를 변경하고 인사 스타일을 순환합니다.
 */
public final class DialogueVarietyManager {
    public static final String STATUS_VARIETY = "dialogue:variety";
    public static final int RECENT_RESPONSE_WINDOW = 20;

    private static final List<String> GREETING_STYLES = List.of(
        "안녕!", "반가워!", "왔구나!", "어서와!", "하이~"
    );

    private final Deque<String> recentResponses = new ArrayDeque<>();
    private int greetingIndex = 0;
    private final Random random = new Random();

    public boolean isDuplicate(String response) {
        try {
            String normalized = response == null ? "" : response.trim();
            if (normalized.isBlank()) {
                return false;
            }
            return this.recentResponses.contains(normalized);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueVarietyManager: isDuplicate failed", e);
            return false;
        }
    }

    public void recordResponse(String response) {
        try {
            String normalized = response == null ? "" : response.trim();
            if (normalized.isBlank()) {
                return;
            }
            this.recentResponses.addLast(normalized);
            while (this.recentResponses.size() > RECENT_RESPONSE_WINDOW) {
                this.recentResponses.removeFirst();
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueVarietyManager: recordResponse failed", e);
        }
    }

    public String ensureVariety(String response, List<String> alternatives) {
        try {
            String normalized = response == null ? "" : response.trim();
            if (!isDuplicate(normalized)) {
                recordResponse(normalized);
                return normalized;
            }

            if (alternatives != null) {
                for (String alt : alternatives) {
                    String altNormalized = alt == null ? "" : alt.trim();
                    if (!altNormalized.isBlank() && !isDuplicate(altNormalized)) {
                        recordResponse(altNormalized);
                        return altNormalized;
                    }
                }
            }

            String varied = varySentenceStructure(normalized);
            recordResponse(varied);
            return varied;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueVarietyManager: ensureVariety failed", e);
            return response == null ? "" : response;
        }
    }

    public String varySentenceStructure(String text) {
        try {
            String normalized = text == null ? "" : text.trim();
            if (normalized.isBlank()) {
                return normalized;
            }
            int variant = this.random.nextInt(3);
            return switch (variant) {
                case 0 -> "음, " + normalized;
                case 1 -> normalized + " 그래.";
                default -> "그러니까... " + normalized;
            };
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueVarietyManager: varySentenceStructure failed", e);
            return text == null ? "" : text;
        }
    }

    public String rotateGreeting() {
        try {
            String greeting = GREETING_STYLES.get(this.greetingIndex % GREETING_STYLES.size());
            this.greetingIndex++;
            return greeting;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueVarietyManager: rotateGreeting failed", e);
            return "안녕!";
        }
    }

    public int recentResponseCount() {
        return this.recentResponses.size();
    }

    public void clear() {
        this.recentResponses.clear();
        this.greetingIndex = 0;
    }
}
