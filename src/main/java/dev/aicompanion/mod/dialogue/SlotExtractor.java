package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts typed slot values from normalized Korean/English text.
 * All methods are stateless and safe to call from any thread.
 */
public final class SlotExtractor {

    private static final Pattern DIGIT_COUNT_PATTERN =
        Pattern.compile("(\\d+)\\s*(?:개|개만|개쯤|블록|블록만|blocks?|ores?|times?)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ENGLISH_COUNT_WORD_PATTERN =
        Pattern.compile("\\b(one|two|three|four|five|six|seven|eight|nine|ten)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern KOREAN_COUNT_WORD_PATTERN =
        Pattern.compile("(\uD55C|\uD558\uB098|\uB450|\uB458|\uC138|\uC14B|\uB124|\uB137"
            + "|\uB2E4\uC12F|\uC5EC\uC12F|\uC77C\uACF1|\uC5EC\uB35F|\uC544\uD649|\uC5F4)"
            + "\\s*(?:\uAC1C|\uAC1C\uB9CC|\uBE14\uB85D|\uBE14\uB85D\uB9CC)?");
    private static final Pattern RADIUS_PATTERN =
        Pattern.compile("(?:\uBC18\uACBD|\\s)\\s*(\\d{1,3})\\s*(?:\uBE14\uB85D|\uCE78|blocks?)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern AREA_DIMENSION_PATTERN =
        Pattern.compile("(\\d{1,2})\\s*[xX×]\\s*(\\d{1,2})", Pattern.CASE_INSENSITIVE);
    private static final Pattern NAMED_NUMBER_PATTERN =
        Pattern.compile("(?:length|depth|radius|range)\\s*(\\d{1,3})", Pattern.CASE_INSENSITIVE);
    private static final Pattern RADIUS_SEGMENT_PATTERN =
        Pattern.compile("(?:\uBC18\uACBD|radius|range)\\s*\\d{1,3}\\s*(?:\uBE14\uB85D|\uCE78|blocks?)?",
            Pattern.CASE_INSENSITIVE);

    private SlotExtractor() {}

    /**
     * Extract a quantity from text.
     * Examples: "3개" → 3, "두 블록" → 2, "조금" → 4, "많이" → 16, "한 스택" → 64.
     * Returns 0 if no quantity found.
     */
    public static int extractQuantity(String text) {
        if (text == null || text.isBlank()) return 0;
        String t = text.toLowerCase(Locale.ROOT);
        return extractQuantityFromNormalizedText(t);
    }

    /**
     * Extract a requested item/block count while ignoring radius or area-size hints.
     * Examples: "반경 8블록에서 화살 3개 주워" → 3, "quarry 5x5" → 0.
     */
    public static int extractCount(String text) {
        if (text == null || text.isBlank()) return 0;
        String scrubbed = text.toLowerCase(Locale.ROOT);
        scrubbed = RADIUS_SEGMENT_PATTERN.matcher(scrubbed).replaceAll(" ");
        scrubbed = AREA_DIMENSION_PATTERN.matcher(scrubbed).replaceAll(" ");
        scrubbed = NAMED_NUMBER_PATTERN.matcher(scrubbed).replaceAll(" ");
        return extractQuantityFromNormalizedText(scrubbed);
    }

    /**
     * Extract a direct integer param from task params.
     * Numeric primitives are used as-is; strings are parsed via quantity/radius helpers.
     */
    public static int extractIntParam(JsonObject params, String key, int defaultValue) {
        if (params == null || key == null || key.isBlank() || !params.has(key) || params.get(key).isJsonNull()) {
            return defaultValue;
        }
        try {
            return Math.max(1, params.get(key).getAsInt());
        } catch (RuntimeException ignored) {
            String raw = params.get(key).getAsString();
            int extracted = "radius".equalsIgnoreCase(key) ? extractRadius(raw) : extractCount(raw);
            return extracted > 0 ? extracted : defaultValue;
        }
    }

    /**
     * Extract width/depth pairs such as "5x5" or "7×3".
     */
    public static int[] extractAreaDimensions(String text, int defaultWidth, int defaultDepth) {
        if (text == null || text.isBlank()) {
            return new int[] {defaultWidth, defaultDepth};
        }
        Matcher matcher = AREA_DIMENSION_PATTERN.matcher(text);
        if (matcher.find()) {
            return new int[] {
                Math.max(1, Integer.parseInt(matcher.group(1))),
                Math.max(1, Integer.parseInt(matcher.group(2)))
            };
        }
        return new int[] {defaultWidth, defaultDepth};
    }

    private static int extractQuantityFromNormalizedText(String t) {
        // Fuzzy quantity words
        if (RegistryLexicon.matchesHalfStack(t)) return 32;
        if (RegistryLexicon.matchesFullStack(t)) return 64;
        if (RegistryLexicon.matchesSlotFew(t)) return 3;
        if (RegistryLexicon.matchesSlotCouple(t)) return 2;
        if (RegistryLexicon.matchesSlotSome(t)) return 3;
        if (RegistryLexicon.matchesSlotMany(t)) return 16;
        if (RegistryLexicon.matchesSlotLittle(t)) return 4;
        // Digit pattern
        Matcher digit = DIGIT_COUNT_PATTERN.matcher(t);
        if (digit.find()) return Integer.parseInt(digit.group(1));
        // English word
        Matcher en = ENGLISH_COUNT_WORD_PATTERN.matcher(t);
        if (en.find()) return wordToInt(en.group(1));
        // Korean numeral
        Matcher kr = KOREAN_COUNT_WORD_PATTERN.matcher(t);
        if (kr.find()) return wordToInt(kr.group(1));
        return 0;
    }

    /**
     * Extract a cardinal direction from text.
     * Returns one of: "forward", "back", "left", "right", "up", "down", or "" if unknown.
     */
    public static String extractDirection(String text) {
        if (text == null || text.isBlank()) return "";
        String t = text.toLowerCase(Locale.ROOT);
        if (contains(t, "앞", "앞쪽", "north", "forward")) return "forward";
        if (contains(t, "뒤", "뒤쪽", "south", "back", "backward")) return "back";
        if (contains(t, "왼", "왼쪽", "west", "left")) return "left";
        if (contains(t, "오른", "오른쪽", "east", "right")) return "right";
        if (contains(t, "위", "위쪽", "up", "above")) return "up";
        if (contains(t, "아래", "아래쪽", "down", "below")) return "down";
        return "";
    }

    /**
     * Resolve an entity target via RegistryLexicon.
     * Returns canonical ID (e.g. "zombie") or "" if unresolved.
     */
    public static String extractEntityTarget(String text) {
        return RegistryLexicon.resolveEntity(text);
    }

    /**
     * Resolve a block target via RegistryLexicon.
     * Returns canonical ID (e.g. "coal") or "" if unresolved.
     */
    public static String extractBlockTarget(String text) {
        return RegistryLexicon.resolveBlock(text);
    }

    /**
     * Resolve an item target via RegistryLexicon.
     * Returns canonical ID (e.g. "pickaxe") or "" if unresolved.
     */
    public static String extractItemTarget(String text) {
        return RegistryLexicon.resolveItem(text);
    }

    /**
     * Resolve a tree type from text.
     * Returns canonical tree key (e.g. "oak", "birch") or "" if unresolved.
     */
    public static String extractTreeType(String text) {
        String resolved = RegistryLexicon.resolveBlock(text);
        return switch (resolved) {
            case "oak", "birch", "spruce", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "bamboo", "crimson", "warped" -> resolved;
            case "wood" -> "";
            default -> "";
        };
    }

    /**
     * Extract a radius (in blocks) from text.
     * Examples: "반경 10블록" → 10, "주변 5칸" → 5, "주변" → 8 (default).
     * Returns default 8 if no explicit radius found but "주변"/"근처" is present.
     * Returns 0 if no radius indication found at all.
     */
    public static int extractRadius(String text) {
        if (text == null || text.isBlank()) return 0;
        String t = text.toLowerCase(Locale.ROOT);
        Matcher m = RADIUS_PATTERN.matcher(t);
        if (m.find()) return Integer.parseInt(m.group(1));
        // Also try plain digit followed by 블록/칸
        Matcher plain = Pattern.compile("(\\d{1,3})\\s*(?:블록|칸|blocks?)").matcher(t);
        if (plain.find()) return Integer.parseInt(plain.group(1));
        // Presence keyword → default radius
        if (contains(t, "주변", "근처", "nearby", "around")) return 8;
        return 0;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static boolean contains(String text, String... parts) {
        for (String p : parts) if (text.contains(p)) return true;
        return false;
    }

    private static int wordToInt(String word) {
        if (word == null) return 0;
        return switch (word.toLowerCase(Locale.ROOT)) {
            case "one",   "\uD55C", "\uD558\uB098" -> 1;
            case "two",   "\uB450", "\uB458"       -> 2;
            case "three", "\uC138", "\uC14B"       -> 3;
            case "four",  "\uB124", "\uB137"       -> 4;
            case "five",  "\uB2E4\uC12F"           -> 5;
            case "six",   "\uC5EC\uC12F"           -> 6;
            case "seven", "\uC77C\uACF1"           -> 7;
            case "eight", "\uC5EC\uB35F"           -> 8;
            case "nine",  "\uC544\uD649"           -> 9;
            case "ten",   "\uC5F4"                 -> 10;
            default -> 0;
        };
    }
}
