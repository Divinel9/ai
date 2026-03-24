package dev.aicompanion.mod.voice;

import java.util.concurrent.ThreadLocalRandom;

public final class VoiceCombatCallout {
    private static final String[] ENGAGE = {
        "voice:combat:engage:1", "voice:combat:engage:2", "voice:combat:engage:3"
    };
    private static final String[] VICTORY = {
        "voice:combat:victory:1", "voice:combat:victory:2", "voice:combat:victory:3"
    };
    private static final String[] RETREAT = {
        "voice:combat:retreat:1", "voice:combat:retreat:2", "voice:combat:retreat:3"
    };
    private static final String[] LOW_HEALTH = {
        "voice:combat:low_health:1", "voice:combat:low_health:2", "voice:combat:low_health:3"
    };

    private VoiceCombatCallout() {
    }

    public static String engageCallout() {
        return pick(ENGAGE);
    }

    public static String victoryCallout() {
        return pick(VICTORY);
    }

    public static String retreatCallout() {
        return pick(RETREAT);
    }

    public static String lowHealthCallout() {
        return pick(LOW_HEALTH);
    }

    private static String pick(String[] pool) {
        return pool[ThreadLocalRandom.current().nextInt(pool.length)];
    }
}
