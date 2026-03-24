package dev.aicompanion.mod.observation.autonomy;

import java.util.Locale;
import java.util.Optional;

public final class ToolDurabilityWarner {
    public static final float DURABILITY_WARNING_PCT = 0.1f;
    public static final float DURABILITY_CRITICAL_PCT = 0.05f;

    public Optional<String> check(int currentDurability, int maxDurability) {
        return check("tool", currentDurability, maxDurability);
    }

    public Optional<String> check(String itemId, int currentDurability, int maxDurability) {
        if (maxDurability <= 0) {
            return Optional.empty();
        }
        double ratio = Math.max(0.0D, currentDurability) / maxDurability;
        return ratio <= DURABILITY_WARNING_PCT
            ? Optional.of("observation:tool_low_durability:item=" + normalize(itemId)
                + ":remaining=" + String.format(Locale.ROOT, "%.2f", ratio))
            : Optional.empty();
    }

    private String normalize(String itemId) {
        return itemId == null || itemId.isBlank() ? "tool" : itemId.toLowerCase(Locale.ROOT);
    }
}
