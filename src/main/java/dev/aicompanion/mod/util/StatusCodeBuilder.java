package dev.aicompanion.mod.util;

import java.util.regex.Pattern;

public final class StatusCodeBuilder {
    /**
     * Matches internal status codes that must never be shown to the player.
     * Format: word:word: (e.g. "observation:danger_surface:", "combat:attack:", "dig:complete:")
     */
    private static final Pattern STATUS_CODE_PATTERN = Pattern.compile("^[a-z_]+:[a-z_]+:.*");

    private final StringBuilder sb;
    public StatusCodeBuilder(String prefix) { this.sb = new StringBuilder(prefix); }
    public StatusCodeBuilder add(String key, Object value) { sb.append(':').append(key).append('=').append(value); return this; }
    public StatusCodeBuilder add(String tag) { sb.append(':').append(tag); return this; }
    public String build() { return sb.toString(); }
    public static String simple(String prefix, String key, Object value) {
        return new StatusCodeBuilder(prefix).add(key, value).build();
    }

    /**
     * Returns true if the text looks like an internal status code (e.g. "observation:danger_surface:hostile=slime").
     * Status codes must never be sent to the player as chat messages.
     */
    public static boolean isStatusCode(String text) {
        return text != null && STATUS_CODE_PATTERN.matcher(text).matches();
    }
}
