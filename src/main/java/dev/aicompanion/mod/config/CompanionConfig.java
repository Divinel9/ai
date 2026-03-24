package dev.aicompanion.mod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.voice.VoiceRuntimeConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Centralized configuration for the AI Companion mod.
 * Saves/loads from {@code config/ai-companion.json} under the game directory.
 * API keys are never stored here; they must come from environment variables or .env files.
 */
public final class CompanionConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = "ai-companion.json";

    private static CompanionConfig instance;

    // --- API settings (keys come from env vars only) ---
    private String llmProvider = "OPENAI"; // OPENAI, CLAUDE, NONE
    private String openaiModel = "";
    private String openaiBaseUrl = "";

    // --- Voice settings ---
    private boolean voiceEnabled = true;
    private String voiceLanguage = "ko";
    private String ttsVoice = "alloy";
    private String ttsModel = "gpt-4o-mini-tts";
    private double ttsSpeed = 1.2;

    // --- Behavior settings ---
    private String companionDefaultName = "AI Companion";
    private String autonomyLevel = "INDEPENDENT"; // CLOSE_SUPPORT, BALANCED, INDEPENDENT
    private String talkativeness = "MEDIUM";       // LOW, MEDIUM, HIGH
    private double followDistance = 4.0;
    private boolean selfVerificationEnabled = true;
    private boolean dynamicCodeGenerationEnabled = true;

    private CompanionConfig() {
    }

    /** Returns the singleton instance, loading from disk on first access. */
    public static CompanionConfig get() {
        if (instance == null) {
            instance = load();
        }
        applyRuntimeOverrides(instance);
        return instance;
    }

    /** Forces a reload from disk. */
    public static CompanionConfig reload() {
        instance = load();
        applyRuntimeOverrides(instance);
        return instance;
    }

    /** Replaces the singleton with the given instance and persists it. */
    public static void apply(CompanionConfig config) {
        instance = config;
        applyRuntimeOverrides(config);
        config.save();
    }

    // ---- Getters / Setters ----

    public String getLlmProvider() {
        return llmProvider;
    }

    public void setLlmProvider(String llmProvider) {
        String normalized = llmProvider == null ? "" : llmProvider.trim().toUpperCase();
        this.llmProvider = switch (normalized) {
            case "CLAUDE", "OPENAI", "NONE" -> normalized;
            default -> "OPENAI";
        };
    }

    public String getOpenaiModel() {
        return openaiModel;
    }

    public void setOpenaiModel(String openaiModel) {
        this.openaiModel = openaiModel == null ? "" : openaiModel;
    }

    public String getOpenaiBaseUrl() {
        return openaiBaseUrl;
    }

    public void setOpenaiBaseUrl(String openaiBaseUrl) {
        this.openaiBaseUrl = openaiBaseUrl == null ? "" : openaiBaseUrl;
    }

    public boolean isVoiceEnabled() {
        return voiceEnabled;
    }

    public void setVoiceEnabled(boolean voiceEnabled) {
        this.voiceEnabled = voiceEnabled;
    }

    public String getVoiceLanguage() {
        return voiceLanguage;
    }

    public void setVoiceLanguage(String voiceLanguage) {
        this.voiceLanguage = voiceLanguage == null ? "ko" : voiceLanguage;
    }

    public String getTtsVoice() {
        return ttsVoice;
    }

    public void setTtsVoice(String ttsVoice) {
        this.ttsVoice = ttsVoice == null ? "alloy" : ttsVoice;
    }

    public String getTtsModel() {
        return ttsModel;
    }

    public void setTtsModel(String ttsModel) {
        this.ttsModel = ttsModel == null ? "gpt-4o-mini-tts" : ttsModel;
    }

    public double getTtsSpeed() {
        return ttsSpeed;
    }

    public void setTtsSpeed(double ttsSpeed) {
        this.ttsSpeed = Math.max(0.25, Math.min(4.0, ttsSpeed));
    }

    public String getCompanionDefaultName() {
        return companionDefaultName;
    }

    public void setCompanionDefaultName(String companionDefaultName) {
        this.companionDefaultName = companionDefaultName == null || companionDefaultName.isBlank()
            ? "AI Companion" : companionDefaultName;
    }

    public String getAutonomyLevel() {
        return autonomyLevel;
    }

    public void setAutonomyLevel(String autonomyLevel) {
        this.autonomyLevel = autonomyLevel == null ? "INDEPENDENT" : autonomyLevel;
    }

    public String getTalkativeness() {
        return talkativeness;
    }

    public void setTalkativeness(String talkativeness) {
        this.talkativeness = talkativeness == null ? "MEDIUM" : talkativeness;
    }

    public double getFollowDistance() {
        return followDistance;
    }

    public void setFollowDistance(double followDistance) {
        this.followDistance = Math.max(1.0, Math.min(32.0, followDistance));
    }

    public boolean isSelfVerificationEnabled() {
        return this.selfVerificationEnabled;
    }

    public void setSelfVerificationEnabled(boolean selfVerificationEnabled) {
        this.selfVerificationEnabled = selfVerificationEnabled;
    }

    public boolean isDynamicCodeGenerationEnabled() {
        return this.dynamicCodeGenerationEnabled;
    }

    public void setDynamicCodeGenerationEnabled(boolean dynamicCodeGenerationEnabled) {
        this.dynamicCodeGenerationEnabled = dynamicCodeGenerationEnabled;
    }

    /** Creates a deep copy for editing in the GUI without mutating the live config. */
    public CompanionConfig copy() {
        String json = GSON.toJson(this);
        return GSON.fromJson(json, CompanionConfig.class);
    }

    // ---- Persistence ----

    private static Path configPath() {
        Path configDir;
        try {
            configDir = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getConfigDir().toAbsolutePath().normalize();
        } catch (Throwable ignored) {
            configDir = Path.of("config");
        }
        return configDir.resolve(FILE_NAME);
    }

    private static CompanionConfig load() {
        Path path = configPath();
        if (Files.isRegularFile(path)) {
            try {
                String json = Files.readString(path);
                CompanionConfig loaded = GSON.fromJson(json, CompanionConfig.class);
                if (loaded != null) {
                    applyRuntimeOverrides(loaded);
                    return loaded;
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("Failed to load config from {}, using defaults", path, e);
            }
        }
        CompanionConfig defaults = new CompanionConfig();
        applyRuntimeOverrides(defaults);
        defaults.save();
        return defaults;
    }

    /** Persists the config to disk. */
    public void save() {
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this));
        } catch (IOException e) {
            AiCompanionMod.LOGGER.error("Failed to save config to {}", path, e);
        }
    }

    private static void applyRuntimeOverrides(CompanionConfig config) {
        if (config == null) {
            return;
        }
        VoiceRuntimeConfig.setVoiceEnabled(config.isVoiceEnabled());
        VoiceRuntimeConfig.setTtsLanguage(config.getVoiceLanguage());
    }

}
