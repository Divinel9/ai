package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.util.math.BlockPos;

public final class NluContextWindowManager {
    static final int CONTEXT_WINDOW_SIZE = 10;
    static final long CONTEXT_WINDOW_EXPIRE_TICKS = 1200L;
    static final double RELEVANCE_THRESHOLD = 0.3D;
    static final int MAX_HISTORY_TOKENS = 150;

    private final Deque<WindowEntry> window = new ArrayDeque<>();

    public void updateWindow(String message, long tick) {
        if (message == null || message.isBlank()) {
            return;
        }
        this.window.addLast(new WindowEntry(message, tick));
        while (this.window.size() > CONTEXT_WINDOW_SIZE) {
            this.window.removeFirst();
        }
        this.window.removeIf(entry -> tick - entry.tick() > CONTEXT_WINDOW_EXPIRE_TICKS);
    }

    public List<String> getRelevantContext(String currentMessage) {
        String normalized = currentMessage == null ? "" : currentMessage.toLowerCase(Locale.ROOT);
        return this.window.stream()
            .map(WindowEntry::message)
            .filter(message -> similarity(normalized, message.toLowerCase(Locale.ROOT)) >= RELEVANCE_THRESHOLD)
            .toList();
    }

    public int size() {
        return this.window.size();
    }

    public String getLatestMessage() {
        return this.window.peekLast() == null ? "" : this.window.peekLast().message();
    }

    public String injectMemoryContext(String prompt, MemoryDialogueAdapter adapter, BlockPos currentPos) {
        String base = prompt == null ? "" : prompt;
        if (adapter == null || currentPos == null) {
            return base;
        }
        String memorySection = adapter.buildMemoryPromptSection(adapter.queryByLocation(currentPos, MemoryDialogueAdapter.LOCATION_QUERY_RADIUS));
        return appendSection(base, memorySection);
    }

    public String injectConversationContext(String prompt, PlayerConversationHistory history) {
        String base = prompt == null ? "" : prompt;
        if (history == null) {
            return base;
        }
        String context = history.toPromptContext(PlayerConversationHistory.DEFAULT_CONTEXT_ENTRIES);
        if (context.isBlank()) {
            return base;
        }
        String trimmed = context.length() <= MAX_HISTORY_TOKENS ? context : context.substring(0, MAX_HISTORY_TOKENS).trim();
        return appendSection(base, "Recent conversation:\n" + trimmed);
    }

    public String injectEmotionContext(String prompt, EmotionState emotion, double intensity) {
        String base = prompt == null ? "" : prompt;
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        return appendSection(
            base,
            "Current emotion=" + resolvedEmotion.name().toLowerCase(Locale.ROOT) + ", intensity=" + Math.max(0.0D, Math.min(1.0D, intensity))
        );
    }

    public String injectRelationshipContext(String prompt, int trustLevel, String nickname) {
        String base = prompt == null ? "" : prompt;
        String normalizedNickname = nickname == null ? "" : nickname.trim();
        String section = "Relationship trust=" + Math.max(0, trustLevel)
            + (normalizedNickname.isBlank() ? "" : ", nickname=" + normalizedNickname);
        return appendSection(base, section);
    }

    private double similarity(String left, String right) {
        if (left.isBlank() || right.isBlank()) {
            return 0.0D;
        }
        Set<String> leftTokens = tokenize(left);
        Set<String> rightTokens = tokenize(right);
        if (leftTokens.isEmpty() || rightTokens.isEmpty()) {
            return 0.0D;
        }
        long overlap = leftTokens.stream().filter(rightTokens::contains).count();
        return overlap / (double) Math.max(leftTokens.size(), rightTokens.size());
    }

    private Set<String> tokenize(String value) {
        return java.util.Arrays.stream(value.split("\\s+"))
            .map(String::trim)
            .filter(token -> !token.isBlank())
            .collect(Collectors.toSet());
    }

    private String appendSection(String prompt, String section) {
        if (section == null || section.isBlank()) {
            return prompt == null ? "" : prompt;
        }
        if (prompt == null || prompt.isBlank()) {
            return section;
        }
        return prompt + "\n" + section;
    }

    private record WindowEntry(String message, long tick) {
    }
}
