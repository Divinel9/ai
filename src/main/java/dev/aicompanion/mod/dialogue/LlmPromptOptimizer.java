package dev.aicompanion.mod.dialogue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Optimizes prompt length to fit within a token budget.
 * Prioritizes recent events over old ones and removes low-importance memories.
 */
public final class LlmPromptOptimizer {
    private static final int DEFAULT_TOKEN_BUDGET = 3000;
    private static final double CHARS_PER_TOKEN_ESTIMATE = 4.0D;
    private static final int MIN_CONTEXT_ENTRIES = 2;

    private int tokenBudget = DEFAULT_TOKEN_BUDGET;

    /**
     * Estimate token count for a string using character-based heuristic.
     */
    public static int estimateTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return (int) Math.ceil(text.length() / CHARS_PER_TOKEN_ESTIMATE);
    }

    /**
     * Trim a list of context entries to fit within the token budget.
     * Entries are expected to be ordered from oldest to newest.
     * Newer entries are prioritized (kept); older/less important ones are dropped.
     *
     * @param entries      context entries, oldest first
     * @param systemPrompt the system prompt that always takes priority
     * @return trimmed list of entries that fit within the budget
     */
    public List<String> trimToFit(List<String> entries, String systemPrompt) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        int promptTokens = estimateTokens(systemPrompt);
        int remainingBudget = Math.max(0, this.tokenBudget - promptTokens);

        // Work backwards from newest
        List<String> reversed = new ArrayList<>(entries);
        java.util.Collections.reverse(reversed);

        List<String> kept = new ArrayList<>();
        int usedTokens = 0;

        for (String entry : reversed) {
            int entryTokens = estimateTokens(entry);
            if (usedTokens + entryTokens <= remainingBudget || kept.size() < MIN_CONTEXT_ENTRIES) {
                kept.add(entry);
                usedTokens += entryTokens;
            }
        }

        // Restore chronological order
        java.util.Collections.reverse(kept);
        return List.copyOf(kept);
    }

    /**
     * Remove low-importance memory entries from a list.
     * Importance is determined by string length as a simple heuristic:
     * very short entries (< 10 chars) are considered low-importance.
     */
    public List<String> removeLowImportance(List<String> memories) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        return memories.stream()
            .filter(m -> m != null && m.length() >= 10)
            .toList();
    }

    /**
     * Full optimization pipeline: remove low-importance, then trim to fit.
     */
    public List<String> optimize(List<String> entries, String systemPrompt) {
        List<String> filtered = removeLowImportance(entries);
        return trimToFit(filtered, systemPrompt);
    }

    /**
     * Check whether a prompt + context would exceed the token budget.
     */
    public boolean wouldExceedBudget(String systemPrompt, List<String> contextEntries) {
        int total = estimateTokens(systemPrompt);
        if (contextEntries != null) {
            for (String entry : contextEntries) {
                total += estimateTokens(entry);
            }
        }
        return total > this.tokenBudget;
    }

    public void setTokenBudget(int budget) {
        this.tokenBudget = Math.max(100, budget);
    }

    public int getTokenBudget() {
        return this.tokenBudget;
    }
}
