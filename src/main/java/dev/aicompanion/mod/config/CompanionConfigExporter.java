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
import java.util.Map;

/**
 * Exports and imports companion configuration to/from JSON files.
 * Supports full export, import, and merging with existing config.
 */
public final class CompanionConfigExporter {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private CompanionConfigExporter() {
    }

    /**
     * Exports the current config to a JSON file at the given path.
     * Returns true on success.
     */
    public static boolean exportToJson(Path outputPath) {
        return exportToJson(CompanionConfig.get(), outputPath);
    }

    /**
     * Exports the given config to a JSON file at the given path.
     * Returns true on success.
     */
    public static boolean exportToJson(CompanionConfig config, Path outputPath) {
        try {
            Files.createDirectories(outputPath.getParent());
            String json = GSON.toJson(config);
            Files.writeString(outputPath, json);
            AiCompanionMod.LOGGER.info("Config exported to {}", outputPath);
            return true;
        } catch (IOException e) {
            AiCompanionMod.LOGGER.error("Failed to export config to {}", outputPath, e);
            return false;
        }
    }

    /**
     * Imports config from a JSON file, fully replacing the current config.
     * Returns the imported config, or null on failure.
     */
    public static CompanionConfig importFromJson(Path inputPath) {
        try {
            if (!Files.isRegularFile(inputPath)) {
                AiCompanionMod.LOGGER.warn("Config import file not found: {}", inputPath);
                return null;
            }
            String json = Files.readString(inputPath);
            CompanionConfig imported = GSON.fromJson(json, CompanionConfig.class);
            if (imported == null) {
                AiCompanionMod.LOGGER.warn("Failed to parse config from {}", inputPath);
                return null;
            }
            CompanionConfig.sanitize(imported);
            CompanionConfig.apply(imported);
            AiCompanionMod.LOGGER.info("Config imported from {}", inputPath);
            return imported;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("Failed to import config from {}", inputPath, e);
            return null;
        }
    }

    /**
     * Merges settings from an external JSON file into the existing config.
     * Only keys present in the import file are overwritten; all other keys keep their current values.
     * Returns the merged config, or null on failure.
     */
    public static CompanionConfig mergeFromJson(Path inputPath) {
        try {
            if (!Files.isRegularFile(inputPath)) {
                AiCompanionMod.LOGGER.warn("Config merge file not found: {}", inputPath);
                return null;
            }
            String importJson = Files.readString(inputPath);
            JsonObject importObj = JsonParser.parseString(importJson).getAsJsonObject();

            CompanionConfig current = CompanionConfig.get();
            String currentJson = GSON.toJson(current);
            JsonObject currentObj = JsonParser.parseString(currentJson).getAsJsonObject();

            // Overlay imported keys onto current config
            for (Map.Entry<String, JsonElement> entry : importObj.entrySet()) {
                currentObj.add(entry.getKey(), entry.getValue());
            }

            CompanionConfig merged = GSON.fromJson(currentObj, CompanionConfig.class);
            if (merged != null) {
                CompanionConfig.sanitize(merged);
                CompanionConfig.apply(merged);
                AiCompanionMod.LOGGER.info("Config merged from {}", inputPath);
            }
            return merged;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.error("Failed to merge config from {}", inputPath, e);
            return null;
        }
    }

    /**
     * Returns the current config as a JSON string (for clipboard or display).
     */
    public static String toJsonString(CompanionConfig config) {
        return GSON.toJson(config);
    }
}
