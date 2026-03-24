package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 대화 디버그 로거.
 * 인텐트 파싱, 응답 생성 파이프라인, 감정 영향, 단계별 성능을 로깅합니다.
 */
public final class DialogueDebugLogger {
    public static final String STATUS_DEBUG = "dialogue:debug";
    public static final int MAX_LOG_ENTRIES = 100;

    private final Deque<DebugEntry> logEntries = new ArrayDeque<>();
    private boolean enabled = false;

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void logIntentParsing(String input, String parsedIntent, double confidence) {
        try {
            if (!this.enabled) return;
            String message = String.format("INTENT: input='%s' -> intent='%s' (conf=%.2f)",
                truncate(input), parsedIntent, confidence);
            addEntry("intent", message);
            AiCompanionMod.LOGGER.debug("[DialogueDebug] {}", message);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueDebugLogger: logIntentParsing failed", e);
        }
    }

    public void logResponseGeneration(String stage, String input, String output, long durationMs) {
        try {
            if (!this.enabled) return;
            String message = String.format("RESPONSE[%s]: '%s' -> '%s' (%dms)",
                stage, truncate(input), truncate(output), durationMs);
            addEntry("response", message);
            AiCompanionMod.LOGGER.debug("[DialogueDebug] {}", message);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueDebugLogger: logResponseGeneration failed", e);
        }
    }

    public void logEmotionInfluence(String emotionState, String originalResponse, String modifiedResponse) {
        try {
            if (!this.enabled) return;
            String message = String.format("EMOTION: state='%s' original='%s' -> modified='%s'",
                emotionState, truncate(originalResponse), truncate(modifiedResponse));
            addEntry("emotion", message);
            AiCompanionMod.LOGGER.debug("[DialogueDebug] {}", message);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueDebugLogger: logEmotionInfluence failed", e);
        }
    }

    public void logPerformance(String stage, long startTimeNanos) {
        try {
            if (!this.enabled) return;
            long elapsed = (System.nanoTime() - startTimeNanos) / 1_000_000L;
            String message = String.format("PERF[%s]: %dms", stage, elapsed);
            addEntry("perf", message);
            AiCompanionMod.LOGGER.debug("[DialogueDebug] {}", message);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueDebugLogger: logPerformance failed", e);
        }
    }

    public void logGeneral(String category, String message) {
        try {
            if (!this.enabled) return;
            String formatted = String.format("[%s] %s", category, message);
            addEntry(category, formatted);
            AiCompanionMod.LOGGER.debug("[DialogueDebug] {}", formatted);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueDebugLogger: logGeneral failed", e);
        }
    }

    public int entryCount() {
        return this.logEntries.size();
    }

    public void clear() {
        this.logEntries.clear();
    }

    public String getStatusCode() {
        return STATUS_DEBUG + ":enabled=" + this.enabled + ":entries=" + this.logEntries.size();
    }

    private void addEntry(String category, String message) {
        this.logEntries.addLast(new DebugEntry(category, message, System.currentTimeMillis()));
        while (this.logEntries.size() > MAX_LOG_ENTRIES) {
            this.logEntries.removeFirst();
        }
    }

    private String truncate(String text) {
        String normalized = text == null ? "" : text.trim();
        if (normalized.length() <= 50) return normalized;
        return normalized.substring(0, 50) + "...";
    }

    private record DebugEntry(String category, String message, long timestamp) {
    }
}
