package dev.aicompanion.mod.data;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Language;

import java.util.HashMap;
import java.util.Map;

/**
 * Auto-builds Korean (and other language) aliases for items and blocks
 * from the Minecraft translation system.
 * <p>
 * TODO: Full implementation requires access to the client-side language system
 * or loading lang JSON files from MC resources at runtime. The current
 * implementation uses {@link Language#getInstance()} which returns the
 * server-side default (English). For Korean aliases, we would need to
 * load the {@code ko_kr.json} lang file from the MC JAR at startup.
 * <p>
 * For now, this class provides an English translation map and a framework
 * for future Korean alias loading.
 */
public final class TranslationAliasBuilder {

    // item translation key -> item registry path
    // e.g. "Wooden Pickaxe" -> "wooden_pickaxe"
    private final Map<String, String> translationToId = new HashMap<>();

    // item registry path -> translated name
    // e.g. "wooden_pickaxe" -> "Wooden Pickaxe"
    private final Map<String, String> idToTranslation = new HashMap<>();

    private static volatile TranslationAliasBuilder instance;

    private TranslationAliasBuilder() {}

    public static TranslationAliasBuilder getInstance() {
        return instance;
    }

    /**
     * Build the translation alias map from the current Language instance.
     * On a dedicated server this returns English names.
     */
    public static TranslationAliasBuilder build() {
        TranslationAliasBuilder builder = new TranslationAliasBuilder();
        int count = 0;

        try {
            for (Item item : Registries.ITEM) {
                String itemPath = Registries.ITEM.getId(item).getPath();
                // Get the translation key (e.g. "item.minecraft.wooden_pickaxe")
                String translationKey = item.getTranslationKey();
                // Resolve using the current Language
                String translated = Language.getInstance().get(translationKey);

                if (translated != null && !translated.equals(translationKey)) {
                    String lower = translated.toLowerCase(java.util.Locale.ROOT);
                    builder.translationToId.put(lower, itemPath);
                    builder.idToTranslation.put(itemPath, translated);
                    count++;
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[TranslationAlias] Failed to build translation map: {}", e.getMessage());
        }

        AiCompanionMod.LOGGER.info("[TranslationAlias] Built alias map with {} entries (server-side language)", count);
        instance = builder;
        return builder;
    }

    /**
     * Look up an item ID from a translated name (case-insensitive).
     * Returns null if not found.
     */
    public String resolveToId(String translatedName) {
        if (translatedName == null || translatedName.isBlank()) return null;
        return translationToId.get(translatedName.toLowerCase(java.util.Locale.ROOT).trim());
    }

    /**
     * Look up the translated name for an item ID.
     * Returns null if not found.
     */
    public String getTranslation(String itemId) {
        if (itemId == null || itemId.isBlank()) return null;
        return idToTranslation.get(itemId.toLowerCase(java.util.Locale.ROOT).trim());
    }

    /**
     * Get the full translation-to-ID map (read-only copy).
     */
    public Map<String, String> getAllAliases() {
        return Map.copyOf(translationToId);
    }

    /**
     * Get the total number of aliases.
     */
    public int size() {
        return translationToId.size();
    }
}
