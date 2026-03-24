package dev.aicompanion.mod.config;

import dev.aicompanion.mod.AiCompanionMod;

/**
 * Provides pre-defined configuration presets for common usage scenarios.
 */
public final class CompanionConfigPresets {

    private CompanionConfigPresets() {
    }

    /**
     * Performance preset: reduced TTS overhead, fewer particles, lower autonomy.
     */
    public static CompanionConfig performance() {
        CompanionConfig config = CompanionConfig.get().copy();
        config.setVoiceEnabled(false);
        config.setTtsSpeed(1.5);
        config.setTalkativeness("LOW");
        config.setAutonomyLevel("CLOSE_SUPPORT");
        config.setSelfVerificationEnabled(false);
        config.setDynamicCodeGenerationEnabled(false);
        AiCompanionMod.LOGGER.info("Applied 'Performance' config preset");
        return config;
    }

    /**
     * Full Feature preset: all features enabled with balanced settings.
     */
    public static CompanionConfig fullFeature() {
        CompanionConfig config = CompanionConfig.get().copy();
        config.setVoiceEnabled(true);
        config.setTtsSpeed(1.2);
        config.setTalkativeness("HIGH");
        config.setAutonomyLevel("INDEPENDENT");
        config.setSelfVerificationEnabled(true);
        config.setDynamicCodeGenerationEnabled(true);
        AiCompanionMod.LOGGER.info("Applied 'Full Feature' config preset");
        return config;
    }

    /**
     * Minimal preset: text only, no voice, low autonomy.
     */
    public static CompanionConfig minimal() {
        CompanionConfig config = CompanionConfig.get().copy();
        config.setVoiceEnabled(false);
        config.setTalkativeness("LOW");
        config.setAutonomyLevel("CLOSE_SUPPORT");
        config.setSelfVerificationEnabled(false);
        config.setDynamicCodeGenerationEnabled(false);
        AiCompanionMod.LOGGER.info("Applied 'Minimal' config preset");
        return config;
    }

    /**
     * Korean preset: Korean voice and language settings optimized for Korean users.
     */
    public static CompanionConfig korean() {
        CompanionConfig config = CompanionConfig.get().copy();
        config.setVoiceEnabled(true);
        config.setVoiceLanguage("ko");
        config.setTtsVoice("alloy");
        config.setTtsSpeed(1.2);
        config.setTalkativeness("MEDIUM");
        config.setAutonomyLevel("BALANCED");
        config.setCompanionDefaultName("AI \ub3d9\ub8cc");
        AiCompanionMod.LOGGER.info("Applied 'Korean' config preset");
        return config;
    }

    /**
     * Applies a preset by name. Valid names: "performance", "full_feature", "minimal", "korean".
     * Returns the applied config, or null if the preset name is not recognized.
     */
    public static CompanionConfig applyPreset(String presetName) {
        if (presetName == null) {
            return null;
        }
        CompanionConfig preset = switch (presetName.toLowerCase().trim()) {
            case "performance" -> performance();
            case "full_feature", "full" -> fullFeature();
            case "minimal" -> minimal();
            case "korean", "ko" -> korean();
            default -> null;
        };
        if (preset != null) {
            CompanionConfig.apply(preset);
        }
        return preset;
    }

    /**
     * Returns the list of available preset names.
     */
    public static String[] availablePresets() {
        return new String[]{"performance", "full_feature", "minimal", "korean"};
    }
}
