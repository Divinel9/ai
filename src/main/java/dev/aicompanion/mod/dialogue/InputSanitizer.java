package dev.aicompanion.mod.dialogue;

import java.util.regex.Pattern;

/**
 * Strips HTML tags, script tags, and other potentially dangerous markup from user input.
 */
public final class InputSanitizer {

    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]*>");
    private static final Pattern SCRIPT_PATTERN = Pattern.compile("(?i)<\\s*script[^>]*>[\\s\\S]*?<\\s*/\\s*script\\s*>");
    private static final Pattern STYLE_PATTERN = Pattern.compile("(?i)<\\s*style[^>]*>[\\s\\S]*?<\\s*/\\s*style\\s*>");
    private static final Pattern EVENT_HANDLER_PATTERN = Pattern.compile("(?i)\\bon\\w+\\s*=");
    private static final Pattern JAVASCRIPT_URI_PATTERN = Pattern.compile("(?i)javascript\\s*:");
    private static final Pattern CONTROL_CHAR_PATTERN = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]");

    private InputSanitizer() {
    }

    /**
     * Sanitizes the input by removing HTML/script tags and control characters.
     *
     * @param input the raw user input
     * @return sanitized input safe for processing
     */
    public static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        String result = input;
        result = SCRIPT_PATTERN.matcher(result).replaceAll("");
        result = STYLE_PATTERN.matcher(result).replaceAll("");
        result = HTML_TAG_PATTERN.matcher(result).replaceAll("");
        result = EVENT_HANDLER_PATTERN.matcher(result).replaceAll("");
        result = JAVASCRIPT_URI_PATTERN.matcher(result).replaceAll("");
        result = CONTROL_CHAR_PATTERN.matcher(result).replaceAll("");
        return result.trim();
    }
}
