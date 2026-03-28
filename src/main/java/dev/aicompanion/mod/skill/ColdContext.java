package dev.aicompanion.mod.skill;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.dialogue.PlayerConversationHistory;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PlayerPreferenceModel;
import dev.aicompanion.mod.relationship.RelationshipState;

import java.util.List;

public record ColdContext(
    String personalityType,
    String emotionState, float emotionIntensity,
    float trustLevel, int interactionCount, String relationshipStage,
    List<String> recentMessages, String conversationTopic,
    List<String> relevantMemories, String playerPreferences,
    String lastPlanSummary, String habitPatterns,
    List<String> recentActionFailures, String plannerTrend, String goalMemory,
    boolean currentCommandOnly
) {
    /**
     * Captures the cold context from a companion entity.
     * This can be EXPENSIVE (1-5ms). Reads from personality, emotion, relationship,
     * conversation history, memory, and preference subsystems.
     */
    public static ColdContext capture(CompanionEntity companion) {
        String personality = capturePersonalityType(companion);
        String emotion = captureEmotionState(companion);
        float intensity = captureEmotionIntensity(companion);
        float trust = captureTrustLevel(companion);
        int interactions = captureInteractionCount(companion);
        String relationship = captureRelationshipStage(companion);
        List<String> messages = captureRecentMessages(companion);
        String topic = captureConversationTopic(companion);
        List<String> memories = captureRelevantMemories(companion);
        String preferences = capturePlayerPreferences(companion);
        String planSummary = captureLastPlanSummary(companion);
        String habits = captureHabitPatterns(companion);
        List<String> actionFailures = captureRecentActionFailures(companion);
        String plannerTrend = capturePlannerTrend(companion);
        String goalMemory = captureGoalMemory(companion);

        return new ColdContext(
            personality, emotion, intensity,
            trust, interactions, relationship,
            messages, topic,
            memories, preferences,
            planSummary, habits,
            actionFailures, plannerTrend, goalMemory,
            true  // currentCommandOnly: prevent LLM from confusing old entity/block names with current command
        );
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("personalityType", personalityType);
        json.addProperty("emotionState", emotionState);
        json.addProperty("emotionIntensity", emotionIntensity);
        json.addProperty("trustLevel", trustLevel);
        json.addProperty("interactionCount", interactionCount);
        json.addProperty("relationshipStage", relationshipStage);

        // Separate current turn from older history to prevent entity/block name contamination
        // The most recent message (index 0) is the current turn; older turns are background only
        if (recentMessages != null && !recentMessages.isEmpty()) {
            json.addProperty("current_turn", recentMessages.get(0));
            if (recentMessages.size() > 1) {
                JsonArray olderArray = new JsonArray();
                for (int i = 1; i < recentMessages.size(); i++) {
                    olderArray.add(recentMessages.get(i));
                }
                json.add("older_history", olderArray);
            }
        } else {
            json.addProperty("current_turn", "");
        }
        json.addProperty("current_command_only", currentCommandOnly);
        json.addProperty("conversationTopic", conversationTopic);

        JsonArray memArray = new JsonArray();
        if (relevantMemories != null) {
            for (String mem : relevantMemories) {
                memArray.add(mem);
            }
        }
        json.add("relevantMemories", memArray);
        json.addProperty("playerPreferences", playerPreferences);
        json.addProperty("lastPlanSummary", lastPlanSummary);
        json.addProperty("habitPatterns", habitPatterns);

        JsonArray failArray = new JsonArray();
        if (recentActionFailures != null) {
            for (String fail : recentActionFailures) {
                failArray.add(fail);
            }
        }
        json.add("recentActionFailures", failArray);
        json.addProperty("plannerTrend", plannerTrend);
        json.addProperty("goalMemory", goalMemory);
        return json;
    }

    private static String capturePersonalityType(CompanionEntity companion) {
        try {
            PersonalityType type = companion.getPersonalityType();
            return type != null ? type.name().toLowerCase(java.util.Locale.ROOT) : "curious";
        } catch (Exception e) {
            return "curious";
        }
    }

    private static String captureEmotionState(CompanionEntity companion) {
        try {
            EmotionController ec = companion.getEmotionController();
            if (ec != null && ec.getCurrent() != null) {
                return ec.getCurrent().name().toLowerCase(java.util.Locale.ROOT);
            }
            return "calm";
        } catch (Exception e) {
            return "calm";
        }
    }

    private static float captureEmotionIntensity(CompanionEntity companion) {
        try {
            EmotionController ec = companion.getEmotionController();
            if (ec != null) {
                return ec.getIntensity();
            }
            return 0.0f;
        } catch (Exception e) {
            return 0.0f;
        }
    }

    private static float captureTrustLevel(CompanionEntity companion) {
        try {
            RelationshipState rs = companion.getRelationshipState();
            if (rs != null) {
                return rs.trust() / 100.0f;
            }
            return 0.5f;
        } catch (Exception e) {
            return 0.5f;
        }
    }

    private static int captureInteractionCount(CompanionEntity companion) {
        try {
            RelationshipState rs = companion.getRelationshipState();
            if (rs != null) {
                return (int) rs.totalInteractions();
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static String captureRelationshipStage(CompanionEntity companion) {
        try {
            RelationshipState rs = companion.getRelationshipState();
            if (rs != null) {
                int familiarity = rs.familiarity();
                int trust = rs.trust();
                if (trust >= 80 && familiarity >= 80) return "best_friend";
                if (trust >= 60 && familiarity >= 50) return "trusted_companion";
                if (trust >= 40 && familiarity >= 30) return "familiar";
                if (familiarity >= 10) return "acquaintance";
                return "stranger";
            }
            return "stranger";
        } catch (Exception e) {
            return "stranger";
        }
    }

    private static List<String> captureRecentMessages(CompanionEntity companion) {
        try {
            PlayerConversationHistory history = companion.getConversationHistory();
            if (history != null) {
                // Limit to 3 turns to prevent LLM from confusing old entity/block names
                // with the current command (e.g. old "door" leaking into new "horse" command)
                List<PlayerConversationHistory.ConversationTurn> turns = history.getRecentMessages(3);
                return turns.stream()
                    .map(turn -> {
                        String player = turn.playerMessage() != null ? turn.playerMessage() : "";
                        String response = turn.companionResponse() != null ? turn.companionResponse() : "";
                        // Strip entity/block specifics from older turns to reduce cross-command contamination
                        return "P:" + player + " C:" + response;
                    })
                    .toList();
            }
            return List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String captureConversationTopic(CompanionEntity companion) {
        try {
            PlayerConversationHistory history = companion.getConversationHistory();
            if (history != null) {
                List<PlayerConversationHistory.ConversationTurn> turns = history.getRecentMessages(1);
                if (!turns.isEmpty()) {
                    String lastMsg = turns.get(0).playerMessage();
                    return lastMsg != null ? lastMsg : "";
                }
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    private static List<String> captureRelevantMemories(CompanionEntity companion) {
        try {
            MemorySystem ms = companion.getMemorySystem();
            if (ms != null) {
                List<MemoryEvent> events = ms.getRecentMemories(5);
                return events.stream()
                    .map(MemoryEvent::summary)
                    .toList();
            }
            return List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String capturePlayerPreferences(CompanionEntity companion) {
        try {
            PlayerPreferenceModel model = companion.getPlayerPreferenceModel();
            if (model != null) {
                return model.summarizePreferences();
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    private static List<String> captureRecentActionFailures(CompanionEntity companion) {
        try {
            MemorySystem ms = companion.getMemorySystem();
            if (ms != null) {
                return ms.summarizeRecentActionFailures(3);
            }
            return List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String capturePlannerTrend(CompanionEntity companion) {
        try {
            MemorySystem ms = companion.getMemorySystem();
            if (ms != null) {
                return ms.summarizePlannerTrend(3);
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    private static String captureGoalMemory(CompanionEntity companion) {
        try {
            MemorySystem ms = companion.getMemorySystem();
            if (ms != null) {
                return ms.summarizeGoalMemory(3);
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    private static String captureLastPlanSummary(CompanionEntity companion) {
        try {
            var brain = companion.getBrainV2();
            if (brain != null) {
                String summary = brain.runtimeBlackboard().lastCompletedSummary();
                if (summary != null && !summary.isBlank()) {
                    return summary;
                }
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    private static String captureHabitPatterns(CompanionEntity companion) {
        try {
            MemorySystem ms = companion.getMemorySystem();
            if (ms != null) {
                List<MemoryEvent> recent = ms.getRecentMemories(20);
                if (recent.isEmpty()) return "";
                long actionCount = recent.stream()
                    .filter(e -> e.summary() != null && e.summary().contains("ACTION_OUTCOME"))
                    .count();
                long combatCount = recent.stream()
                    .filter(e -> e.summary() != null && (e.summary().contains("combat") || e.summary().contains("attack")))
                    .count();
                long gatherCount = recent.stream()
                    .filter(e -> e.summary() != null && (e.summary().contains("mine") || e.summary().contains("gather") || e.summary().contains("farm")))
                    .count();
                StringBuilder sb = new StringBuilder();
                if (combatCount > 3) sb.append("combat-heavy ");
                if (gatherCount > 3) sb.append("gather-focused ");
                if (actionCount > 10) sb.append("very-active ");
                return sb.toString().trim();
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }
}
