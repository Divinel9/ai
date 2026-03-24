package dev.aicompanion.mod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Migrates configuration files between mod versions.
 * Handles renamed keys, new default values, and creates backups before migration.
 */
public final class CompanionConfigMigrator {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int CURRENT_VERSION = 2;
    private static final String VERSION_KEY = "configVersion";
    private static final DateTimeFormatter BACKUP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /** Mapping of old key names to new key names for each version migration. */
    private static final Map<String, String> V1_TO_V2_RENAMES = new LinkedHashMap<>();

    static {
        V1_TO_V2_RENAMES.put("defaultName", "companionDefaultName");
        V1_TO_V2_RENAMES.put("llm_provider", "llmProvider");
        V1_TO_V2_RENAMES.put("voice_enabled", "voiceEnabled");
        V1_TO_V2_RENAMES.put("voice_language", "voiceLanguage");
        V1_TO_V2_RENAMES.put("tts_voice", "ttsVoice");
        V1_TO_V2_RENAMES.put("tts_model", "ttsModel");
        V1_TO_V2_RENAMES.put("tts_speed", "ttsSpeed");
        V1_TO_V2_RENAMES.put("follow_distance", "followDistance");
        V1_TO_V2_RENAMES.put("autonomy_level", "autonomyLevel");
    }

    private CompanionConfigMigrator() {
    }

    /**
     * Checks if the config file at the given path needs migration, and performs it if necessary.
     * Returns true if migration was performed.
     */
    public static boolean migrateIfNeeded(Path configPath) {
        if (!Files.isRegularFile(configPath)) {
            return false;
        }
        try {
            String json = Files.readString(configPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            int version = root.has(VERSION_KEY) ? root.get(VERSION_KEY).getAsInt() : 1;

            if (version >= CURRENT_VERSION) {
                return false;
            }

            backupConfig(configPath);

            JsonObject migrated = root.deepCopy();
            if (version < 2) {
                migrated = migrateV1ToV2(migrated);
            }

            migrated.addProperty(VERSION_KEY, CURRENT_VERSION);
            Files.writeString(configPath, GSON.toJson(migrated));
            AiCompanionMod.LOGGER.info("Migrated config from version {} to {}", version, CURRENT_VERSION);
            return true;

        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("Failed to migrate config at {}", configPath, e);
            return false;
        }
    }

    /**
     * Creates a timestamped backup of the config file.
     */
    public static void backupConfig(Path configPath) {
        if (!Files.isRegularFile(configPath)) {
            return;
        }
        try {
            String timestamp = LocalDateTime.now().format(BACKUP_FORMAT);
            String fileName = configPath.getFileName().toString();
            String backupName = fileName.replace(".json", "_backup_" + timestamp + ".json");
            Path backupPath = configPath.resolveSibling(backupName);
            Files.copy(configPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
            AiCompanionMod.LOGGER.info("Config backup created at {}", backupPath);
        } catch (IOException e) {
            AiCompanionMod.LOGGER.warn("Failed to create config backup", e);
        }
    }

    /**
     * Returns the current config version number.
     */
    public static int getCurrentVersion() {
        return CURRENT_VERSION;
    }

    private static JsonObject migrateV1ToV2(JsonObject root) {
        JsonObject result = root.deepCopy();

        // Rename keys
        for (Map.Entry<String, String> entry : V1_TO_V2_RENAMES.entrySet()) {
            String oldKey = entry.getKey();
            String newKey = entry.getValue();
            if (result.has(oldKey) && !result.has(newKey)) {
                result.add(newKey, result.get(oldKey));
                result.remove(oldKey);
            }
        }

        // Add new default values for V2 fields if missing
        addDefaultIfMissing(result, "selfVerificationEnabled", true);
        addDefaultIfMissing(result, "dynamicCodeGenerationEnabled", true);

        return result;
    }

    private static void addDefaultIfMissing(JsonObject obj, String key, boolean defaultValue) {
        if (!obj.has(key)) {
            obj.addProperty(key, defaultValue);
        }
    }

    @SuppressWarnings("unused")
    private static void addDefaultIfMissing(JsonObject obj, String key, String defaultValue) {
        if (!obj.has(key)) {
            obj.addProperty(key, defaultValue);
        }
    }

    @SuppressWarnings("unused")
    private static void addDefaultIfMissing(JsonObject obj, String key, double defaultValue) {
        if (!obj.has(key)) {
            obj.addProperty(key, defaultValue);
        }
    }
}
