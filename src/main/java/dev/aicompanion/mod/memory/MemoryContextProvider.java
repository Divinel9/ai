package dev.aicompanion.mod.memory;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Extracts useful memory context for LLM decision-making prompts.
 *
 * Distilled from CompanionMemoryStore's 9970-line retrieval system.
 * Provides:
 * - Strategy value summaries (what worked, what didn't)
 * - Recent action failure summaries
 * - Player feedback trends
 * - Player preference hints
 * - Exploration/gather/farming trend summaries
 *
 * All methods are safe to call with any companion state; they degrade
 * gracefully and never throw.
 */
public final class MemoryContextProvider {

    private MemoryContextProvider() {}

    /**
     * Builds a JSON object containing enriched memory context for the LLM.
     * Designed to be merged into the AgentContextBuilder's root JSON.
     */
    public static JsonObject buildMemoryContext(CompanionEntity companion) {
        JsonObject json = new JsonObject();
        if (companion == null) {
            return json;
        }

        MemorySystem mem = companion.getMemorySystem();
        if (mem == null) {
            return json;
        }

        // ── Strategy value summaries (what worked / what to avoid) ──
        addStrategyValues(json, mem);

        // ── Recent trends ──
        addTrends(json, mem);

        // ── Recent action failures ──
        addRecentFailures(json, mem);

        // ── Player preferences ──
        addPlayerPreferences(json, companion);

        // ── Recent player feedback ──
        addPlayerFeedback(json, mem);

        return json;
    }

    /**
     * Returns a compact list of planning-relevant memory strings.
     * Suitable for injecting into a system or user prompt as bullet points.
     */
    public static List<String> buildPlanningHints(CompanionEntity companion, int limit) {
        List<String> hints = new ArrayList<>();
        if (companion == null || limit <= 0) {
            return hints;
        }

        MemorySystem mem = companion.getMemorySystem();
        if (mem == null) {
            return hints;
        }

        int effectiveLimit = Math.max(1, Math.min(limit, 20));

        // Top positive strategies
        addIfNotBlank(hints, mem.summarizeTopStrategyValues(
            2, true, "inventory_", "gather_", "farm_", "explore_", "combat_"),
            "Reuse: ", effectiveLimit);

        // Top negative strategies
        addIfNotBlank(hints, mem.summarizeTopStrategyValues(
            2, false, "inventory_", "gather_", "farm_", "explore_", "combat_"),
            "Avoid: ", effectiveLimit);

        // Recent trends
        addIfNotBlank(hints, mem.summarizeExplorationTargetTrend(3),
            "Exploration trend: ", effectiveLimit);
        addIfNotBlank(hints, mem.summarizeGatherResourceTrend(3),
            "Gather trend: ", effectiveLimit);
        addIfNotBlank(hints, mem.summarizeFarmingTargetTrend(3),
            "Farming trend: ", effectiveLimit);
        addIfNotBlank(hints, mem.summarizeEpisodeOutcomeTrend(3),
            "Episode trend: ", effectiveLimit);
        addIfNotBlank(hints, mem.summarizePlayerFeedbackTrend(3),
            "Player feedback: ", effectiveLimit);
        addIfNotBlank(hints, mem.summarizeStrategyValueTrend(3),
            "Strategy trend: ", effectiveLimit);

        // Recent failures
        List<String> failures = mem.summarizeRecentActionFailures(2);
        for (String f : failures) {
            addIfNotBlank(hints, f, "Recent failure: ", effectiveLimit);
        }

        // Player preferences
        try {
            PlayerPreferenceModel prefs = companion.getPlayerPreferenceModel();
            if (prefs != null) {
                addIfNotBlank(hints, prefs.summarizePreferences(),
                    "Player prefs: ", effectiveLimit);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemoryContextProvider] Swallowed exception", ignored); // graceful degradation
        }

        return hints;
    }

    // ── Internal helpers ──────────────────────────────────────────────

    private static void addStrategyValues(JsonObject json, MemorySystem mem) {
        try {
            String positive = mem.summarizeTopStrategyValues(
                3, true, "inventory_", "gather_", "farm_", "explore_", "combat_");
            String negative = mem.summarizeTopStrategyValues(
                3, false, "inventory_", "gather_", "farm_", "explore_", "combat_");
            if (positive != null && !positive.isBlank()) {
                json.addProperty("strategies_reuse", positive);
            }
            if (negative != null && !negative.isBlank()) {
                json.addProperty("strategies_avoid", negative);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemoryContextProvider] Swallowed exception", ignored); // graceful degradation
        }
    }

    private static void addTrends(JsonObject json, MemorySystem mem) {
        try {
            addPropertyIfNotBlank(json, "exploration_trend",
                mem.summarizeExplorationTargetTrend(3));
            addPropertyIfNotBlank(json, "gather_trend",
                mem.summarizeGatherResourceTrend(3));
            addPropertyIfNotBlank(json, "farming_trend",
                mem.summarizeFarmingTargetTrend(3));
            addPropertyIfNotBlank(json, "episode_trend",
                mem.summarizeEpisodeOutcomeTrend(3));
            addPropertyIfNotBlank(json, "strategy_value_trend",
                mem.summarizeStrategyValueTrend(3));
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemoryContextProvider] Swallowed exception", ignored); // graceful degradation
        }
    }

    private static void addRecentFailures(JsonObject json, MemorySystem mem) {
        try {
            List<String> failures = mem.summarizeRecentActionFailures(3);
            if (failures != null && !failures.isEmpty()) {
                JsonArray arr = new JsonArray();
                failures.stream()
                    .filter(f -> f != null && !f.isBlank())
                    .limit(3)
                    .forEach(arr::add);
                if (!arr.isEmpty()) {
                    json.add("recent_failures", arr);
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemoryContextProvider] Swallowed exception", ignored); // graceful degradation
        }
    }

    private static void addPlayerPreferences(JsonObject json, CompanionEntity companion) {
        try {
            PlayerPreferenceModel prefs = companion.getPlayerPreferenceModel();
            if (prefs == null) {
                return;
            }
            addPropertyIfNotBlank(json, "player_preferences", prefs.summarizePreferences());
            addPropertyIfNotBlank(json, "player_feedback_trend",
                companion.getMemorySystem().summarizePlayerFeedbackTrend(3));
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemoryContextProvider] Swallowed exception", ignored); // graceful degradation
        }
    }

    private static void addPlayerFeedback(JsonObject json, MemorySystem mem) {
        try {
            List<String> feedback = mem.summarizeRecentPlayerFeedback(3);
            if (feedback != null && !feedback.isEmpty()) {
                JsonArray arr = new JsonArray();
                feedback.stream()
                    .filter(f -> f != null && !f.isBlank())
                    .limit(3)
                    .forEach(arr::add);
                if (!arr.isEmpty()) {
                    json.add("recent_player_feedback", arr);
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[MemoryContextProvider] Swallowed exception", ignored); // graceful degradation
        }
    }

    private static void addPropertyIfNotBlank(JsonObject json, String key, String value) {
        if (value != null && !value.isBlank()) {
            json.addProperty(key, value);
        }
    }

    private static void addIfNotBlank(List<String> list, String value, String prefix, int limit) {
        if (list.size() >= limit) {
            return;
        }
        if (value != null && !value.isBlank()) {
            list.add(prefix + value);
        }
    }
}
