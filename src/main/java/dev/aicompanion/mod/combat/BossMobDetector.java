package dev.aicompanion.mod.combat;

import java.util.Set;

public final class BossMobDetector {
    static final String[] BOSS_TYPES = {"wither", "ender_dragon", "elder_guardian", "warden"};
    private static final Set<String> BOSS_SET = Set.of(BOSS_TYPES);
    private static final int DEFAULT_THREAT_LEVEL = 1;
    private static final int ELDER_GUARDIAN_THREAT = 3;
    private static final int WARDEN_THREAT = 4;
    private static final int WITHER_THREAT = 5;
    private static final int ENDER_DRAGON_THREAT = 5;

    public boolean isBoss(String targetTypeKey) {
        return isBossMob(targetTypeKey);
    }

    public String emitBossAlert(String targetTypeKey) {
        return "combat:alert:boss:" + normalizeType(targetTypeKey);
    }

    public boolean isBossMob(String entityType) {
        return BOSS_SET.contains(normalizeType(entityType));
    }

    public int getBossThreatLevel(String entityType) {
        return switch (normalizeType(entityType)) {
            case "wither" -> WITHER_THREAT;
            case "ender_dragon" -> ENDER_DRAGON_THREAT;
            case "warden" -> WARDEN_THREAT;
            case "elder_guardian" -> ELDER_GUARDIAN_THREAT;
            default -> DEFAULT_THREAT_LEVEL;
        };
    }

    private String normalizeType(String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return "unknown";
        }
        int namespaceIndex = entityType.indexOf(':');
        return namespaceIndex >= 0 ? entityType.substring(namespaceIndex + 1) : entityType;
    }
}
