package dev.aicompanion.mod.config;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Validates configuration values and reports warnings for invalid combinations.
 */
public final class CompanionConfigValidator {

    private static final Set<String> VALID_LLM_PROVIDERS = Set.of("OPENAI", "CLAUDE", "OLLAMA", "NONE");
    private static final Set<String> VALID_AUTONOMY_LEVELS = Set.of("CLOSE_SUPPORT", "BALANCED", "INDEPENDENT");
    private static final Set<String> VALID_TALKATIVENESS = Set.of("LOW", "MEDIUM", "HIGH");
    private static final Set<String> VALID_LANGUAGES = Set.of("ko", "en", "ja", "zh");
    private static final double TTS_SPEED_MIN = 0.25;
    private static final double TTS_SPEED_MAX = 4.0;
    private static final double FOLLOW_DISTANCE_MIN = 1.0;
    private static final double FOLLOW_DISTANCE_MAX = 32.0;

    private CompanionConfigValidator() {
    }

    /**
     * Validates the given config and returns a list of warning messages.
     * An empty list means the config is valid.
     */
    public static List<String> validate(CompanionConfig config) {
        List<String> warnings = new ArrayList<>();
        if (config == null) {
            warnings.add("Config is null");
            return warnings;
        }

        validateLlmProvider(config, warnings);
        validateVoiceSettings(config, warnings);
        validateBehaviorSettings(config, warnings);
        validateApiKeyAvailability(config, warnings);

        return warnings;
    }

    /**
     * Validates and logs warnings. Returns true if the config is valid (no errors, only warnings).
     */
    public static boolean validateAndLog(CompanionConfig config) {
        List<String> warnings = validate(config);
        for (String warning : warnings) {
            AiCompanionMod.LOGGER.warn("[ConfigValidator] {}", warning);
        }
        return warnings.isEmpty();
    }

    /**
     * Checks whether a string looks like a valid API key format.
     * Does not verify the key against the API — only checks structural patterns.
     */
    public static boolean isValidApiKeyFormat(String key, String provider) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String trimmed = key.trim();
        if (trimmed.length() < 10) {
            return false;
        }
        if ("OPENAI".equalsIgnoreCase(provider)) {
            return trimmed.startsWith("sk-");
        }
        if ("CLAUDE".equalsIgnoreCase(provider)) {
            return trimmed.startsWith("sk-ant-");
        }
        return true;
    }

    private static void validateLlmProvider(CompanionConfig config, List<String> warnings) {
        String provider = config.getLlmProvider();
        if (provider == null || !VALID_LLM_PROVIDERS.contains(provider)) {
            warnings.add("Invalid LLM provider: '" + provider + "'. Expected one of: " + VALID_LLM_PROVIDERS);
        }
    }

    private static void validateVoiceSettings(CompanionConfig config, List<String> warnings) {
        if (config.isVoiceEnabled()) {
            String lang = config.getVoiceLanguage();
            if (lang == null || !VALID_LANGUAGES.contains(lang)) {
                warnings.add("Unsupported voice language: '" + lang + "'. Supported: " + VALID_LANGUAGES);
            }

            String ttsVoice = config.getTtsVoice();
            if (ttsVoice == null || ttsVoice.isBlank()) {
                warnings.add("TTS voice is empty; TTS may not function correctly");
            }

            String ttsModel = config.getTtsModel();
            if (ttsModel == null || ttsModel.isBlank()) {
                warnings.add("TTS model is empty; TTS may not function correctly");
            }

            double speed = config.getTtsSpeed();
            if (speed < TTS_SPEED_MIN || speed > TTS_SPEED_MAX) {
                warnings.add("TTS speed " + speed + " is outside valid range [" + TTS_SPEED_MIN + ", " + TTS_SPEED_MAX + "]");
            }
        }

        if ("NONE".equals(config.getLlmProvider()) && config.isVoiceEnabled()) {
            warnings.add("Voice is enabled but LLM provider is NONE — voice responses may not work");
        }
    }

    private static void validateBehaviorSettings(CompanionConfig config, List<String> warnings) {
        String autonomy = config.getAutonomyLevel();
        if (autonomy == null || !VALID_AUTONOMY_LEVELS.contains(autonomy)) {
            warnings.add("Invalid autonomy level: '" + autonomy + "'. Expected one of: " + VALID_AUTONOMY_LEVELS);
        }

        String talkativeness = config.getTalkativeness();
        if (talkativeness == null || !VALID_TALKATIVENESS.contains(talkativeness)) {
            warnings.add("Invalid talkativeness: '" + talkativeness + "'. Expected one of: " + VALID_TALKATIVENESS);
        }

        double followDist = config.getFollowDistance();
        if (followDist < FOLLOW_DISTANCE_MIN || followDist > FOLLOW_DISTANCE_MAX) {
            warnings.add("Follow distance " + followDist + " is outside valid range [" + FOLLOW_DISTANCE_MIN + ", " + FOLLOW_DISTANCE_MAX + "]");
        }

        String name = config.getCompanionDefaultName();
        if (name == null || name.isBlank()) {
            warnings.add("Companion default name is empty");
        }
    }

    private static void validateApiKeyAvailability(CompanionConfig config, List<String> warnings) {
        String provider = config.getLlmProvider();
        if ("OPENAI".equals(provider)) {
            String key = System.getenv("OPENAI_API_KEY");
            if (key == null || key.isBlank()) {
                warnings.add("LLM provider is OPENAI but OPENAI_API_KEY environment variable is not set");
            } else if (!isValidApiKeyFormat(key, "OPENAI")) {
                warnings.add("OPENAI_API_KEY does not look like a valid OpenAI key (expected 'sk-' prefix)");
            }
        } else if ("CLAUDE".equals(provider)) {
            String key = System.getenv("ANTHROPIC_API_KEY");
            if (key == null || key.isBlank()) {
                warnings.add("LLM provider is CLAUDE but ANTHROPIC_API_KEY environment variable is not set");
            } else if (!isValidApiKeyFormat(key, "CLAUDE")) {
                warnings.add("ANTHROPIC_API_KEY does not look like a valid Anthropic key (expected 'sk-ant-' prefix)");
            }
        }
    }
}
