package dev.aicompanion.mod.combat;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class CombatTargeting {
    public static final double NEARBY_TARGET_RANGE = 12.0D;
    public static final double EXPLICIT_PURSUIT_RANGE = 24.0D;

    private static final Map<String, String> TARGET_ALIASES = new LinkedHashMap<>();

    static {
        registerAlias("hostile", "hostile", "적대적", "적", "몹", "몬스터");
        registerAlias("slime", "slime", "슬라임");
        registerAlias("creeper", "creeper", "크리퍼");
        registerAlias("skeleton", "skeleton", "스켈레톤", "해골");
        registerAlias("zombie", "zombie", "좀비");
        registerAlias("spider", "spider", "거미", "spider jockey");
        registerAlias("witch", "witch", "마녀");
    }

    private CombatTargeting() {
    }

    public static String normalizeRequestedTarget(String requestedTarget) {
        String normalized = normalizeText(requestedTarget);
        if (normalized.isBlank()) {
            return "";
        }
        for (Map.Entry<String, String> entry : TARGET_ALIASES.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return normalized.replaceAll("[^a-z0-9]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    public static String inferRequestedTargetFromText(String text) {
        return normalizeRequestedTarget(text);
    }

    public static boolean isNearbyOnlyRequest(String text) {
        String normalized = normalizeText(text);
        return normalized.contains("근처")
            || normalized.contains("주변")
            || normalized.contains("근체")
            || normalized.contains("nearby")
            || normalized.contains("close by")
            || normalized.contains("right here");
    }

    public static double pursuitRange(boolean nearbyOnly) {
        return nearbyOnly ? NEARBY_TARGET_RANGE : EXPLICIT_PURSUIT_RANGE;
    }

    private static String normalizeText(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT).trim();
    }

    private static void registerAlias(String canonical, String... aliases) {
        for (String alias : aliases) {
            TARGET_ALIASES.put(alias.toLowerCase(Locale.ROOT), canonical);
        }
    }
}
