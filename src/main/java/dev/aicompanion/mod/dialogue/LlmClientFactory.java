package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;

/**
 * Creates the active {@link DialogueModelClient} based on runtime configuration.
 *
 * Set {@code LLM_PROVIDER=claude} (env) or {@code llm.provider=claude}
 * (config/ai-companion.properties) to switch to the Claude backend.
 * Defaults to OpenAI when not set or unrecognised.
 */
public final class LlmClientFactory {

    private LlmClientFactory() {
    }

    public static DialogueModelClient create() {
        LlmProviderConfig config = LlmProviderConfig.load();
        if (config.isClaude()) {
            return new ClaudeDialogueModelClient();
        }
        if (config.isNone()) {
            return new NoOpDialogueModelClient();
        }
        return new OpenAiDialogueModelClient();
    }

    public static DialogueModelClient create(String provider) {
        String normalized = provider == null ? "" : provider.trim().toLowerCase();
        return switch (normalized) {
            case "claude", "anthropic" -> new ClaudeDialogueModelClient();
            case "none", "off", "disabled" -> new NoOpDialogueModelClient();
            default -> new OpenAiDialogueModelClient();
        };
    }

    public static String injectTeachingContext(String prompt, List<String> teachings) {
        List<String> resolvedTeachings = teachings == null ? List.of() : teachings.stream().filter(value -> value != null && !value.isBlank()).limit(5).toList();
        if (resolvedTeachings.isEmpty()) {
            return prompt == null ? "" : prompt;
        }
        String safePrompt = prompt == null ? "" : prompt;
        try {
            JsonObject root = JsonParser.parseString(safePrompt).getAsJsonObject();
            JsonArray array = new JsonArray();
            resolvedTeachings.forEach(array::add);
            root.add("teachings", array);
            root.addProperty("teaching_context", "You have been taught: " + String.join("; ", resolvedTeachings));
            return root.toString();
        } catch (RuntimeException ignored) {
            return safePrompt + "\nYou have been taught: " + String.join("; ", resolvedTeachings);
        }
    }
}
