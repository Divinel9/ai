package dev.aicompanion.mod.relationship;

/**
 * Social bond progression system.
 * STRANGER -> ACQUAINTANCE -> COMPANION -> PARTNER -> SOULMATE
 * Each level unlocks new behaviors and visual indicators.
 */
public final class SocialBondLevel {
    private static final int ACQUAINTANCE_THRESHOLD = 30;
    private static final int COMPANION_THRESHOLD = 100;
    private static final int PARTNER_THRESHOLD = 200;
    private static final int SOULMATE_THRESHOLD = 350;

    public enum Level {
        STRANGER(0),
        ACQUAINTANCE(1),
        COMPANION(2),
        PARTNER(3),
        SOULMATE(4);

        private final int tier;

        Level(int tier) {
            this.tier = tier;
        }

        public int tier() {
            return tier;
        }
    }

    public Level calculateLevel(RelationshipState state) {
        try {
            if (state == null) return Level.STRANGER;
            int total = state.trust() + state.familiarity() + state.cooperation()
                + state.sharedExperiences() * 2;
            if (total >= SOULMATE_THRESHOLD) return Level.SOULMATE;
            if (total >= PARTNER_THRESHOLD) return Level.PARTNER;
            if (total >= COMPANION_THRESHOLD) return Level.COMPANION;
            if (total >= ACQUAINTANCE_THRESHOLD) return Level.ACQUAINTANCE;
            return Level.STRANGER;
        } catch (Exception e) {
            return Level.STRANGER;
        }
    }

    public boolean canShareMemories(Level level) {
        try {
            return level.tier() >= Level.COMPANION.tier();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean canPlayGames(Level level) {
        try {
            return level.tier() >= Level.ACQUAINTANCE.tier();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean canGiveGifts(Level level) {
        try {
            return level.tier() >= Level.COMPANION.tier();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean canSacrifice(Level level) {
        try {
            return level.tier() >= Level.PARTNER.tier();
        } catch (Exception e) {
            return false;
        }
    }

    public String particleType(Level level) {
        try {
            return switch (level) {
                case SOULMATE -> "particle:enchant";
                case PARTNER -> "particle:heart";
                case COMPANION -> "particle:happy_villager";
                case ACQUAINTANCE -> "particle:note";
                case STRANGER -> "particle:none";
            };
        } catch (Exception e) {
            return "particle:none";
        }
    }

    public String statusCode(RelationshipState state) {
        try {
            Level level = calculateLevel(state);
            return "bond:level=" + level.name() + ":tier=" + level.tier();
        } catch (Exception e) {
            return "bond:error:" + e.getMessage();
        }
    }
}
