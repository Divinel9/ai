package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;

public final class RelationshipDialogue {
    static final double TRUST_LOW = 0.3D;
    static final double TRUST_MID = 0.7D;
    static final double TRUST_HIGH = 0.9D;
    static final String STYLE_FORMAL = "style.formal";
    static final String STYLE_FRIENDLY = "style.friendly";
    static final String STYLE_INTIMATE = "style.intimate";
    static final int GIFT_HIGH_TRUST_DELTA = 5;
    static final int SEVERE_BETRAYAL_THRESHOLD = 3;
    static final String NICKNAME_MARKER = "{nickname}";
    static final int EMOTION_SHARE_TRUST_THRESHOLD = 50;
    public static final int SECRET_SHARE_TRUST_THRESHOLD = 90;
    public static final int PROMISE_TRUST_THRESHOLD = 70;
    private static final int RELATIONSHIP_VARIANTS = 3;
    private static final String RELATIONSHIP_KEY_PREFIX = "relationship.line";
    private static final String RELATIONSHIP_DELTA_UP = "dialogue:relationship:trust_up";
    private static final String RELATIONSHIP_DELTA_DOWN = "dialogue:relationship:trust_down";
    private static final String RELATIONSHIP_DELTA_STEADY = "dialogue:relationship:steady";
    private static final String FLOWER_ITEM_MARKER = "flower";
    private static final String TULIP_ITEM_MARKER = "tulip";
    private static final String ROSE_ITEM_MARKER = "rose";
    private static final String DANDELION_ITEM_MARKER = "dandelion";

    public String getDialogueStyleCode(double trustLevel) {
        if (trustLevel >= 80.0D) {
            return STYLE_INTIMATE;
        }
        if (trustLevel >= 30.0D) {
            return STYLE_FRIENDLY;
        }
        return STYLE_FORMAL;
    }

    public String getRelationshipLine(double trustLevel, int seed) {
        double normalizedTrust = normalizeTrust(trustLevel);
        String relationshipBand = normalizedTrust >= TRUST_HIGH
            ? "secret"
            : normalizedTrust >= TRUST_MID ? "warm" : normalizedTrust >= TRUST_LOW ? "friendly" : "formal";
        String key = RELATIONSHIP_KEY_PREFIX + "." + relationshipBand;
        String fallback = "dialogue:relationship:" + relationshipBand + ":v" + variant(seed);
        return ResponseTemplateLoader.getAvoidingRecent(key, fallback, "");
    }

    public String getRelationshipLine(double trustLevel, int seed, EmotionState emotion) {
        String key = RELATIONSHIP_KEY_PREFIX + "." + relationKey(trustLevel);
        String fallback = getRelationshipLine(trustLevel, seed);
        return ResponseTemplateLoader.getWithEmotion(key, fallback, emotion);
    }

    public String getRelationshipDeltaLine(double previousTrust, double currentTrust) {
        if (currentTrust > previousTrust) {
            return RELATIONSHIP_DELTA_UP;
        }
        if (currentTrust < previousTrust) {
            return RELATIONSHIP_DELTA_DOWN;
        }
        return RELATIONSHIP_DELTA_STEADY;
    }

    public String getDialogueForTrust(String key, int trust) {
        String resolvedKey = key == null || key.isBlank() ? "relationship.generic" : key;
        return ResponseTemplateLoader.getWithRelation(resolvedKey, resolvedKey, trust);
    }

    public String emitGiftReaction(String itemId, int trustDelta) {
        String itemKey = itemId == null || itemId.isBlank() ? "unknown" : itemId;
        String key = trustDelta >= GIFT_HIGH_TRUST_DELTA ? "relationship.gift.high" : "relationship.gift.normal";
        String fallback = "relationship:gift:" + itemKey + ":delta=" + trustDelta;
        return ResponseTemplateLoader.get(key, ResponseTemplateLoader.get(trustDelta >= GIFT_HIGH_TRUST_DELTA ? "relationship.gift.reaction.high" : "relationship.gift.reaction", fallback)) + "|item=" + itemKey;
    }

    public String emitBetrayalReaction(int severity) {
        String betrayalCode = new BetrayalDetector().escalateBetrayalResponse(severity);
        String fallbackKey = severity >= SEVERE_BETRAYAL_THRESHOLD ? "relationship.betrayal.severe" : "relationship.betrayal";
        return ResponseTemplateLoader.get("relationship.betrayal", ResponseTemplateLoader.get(fallbackKey, betrayalCode)) + "|severity=" + severity;
    }

    public String emitForgivenessReaction(boolean accepted) {
        String key = accepted ? "relationship.forgiveness.accept" : "relationship.forgiveness.reject";
        String fallback = accepted ? "relationship:forgiveness:accepted" : "relationship:forgiveness:refused";
        return ResponseTemplateLoader.get(key, ResponseTemplateLoader.get(accepted ? "relationship.forgiveness.accepted" : "relationship.forgiveness.refused", fallback));
    }

    public String insertNickname(String response, String nickname) {
        String base = response == null ? "" : response;
        String resolvedNickname = nickname == null ? "" : nickname.trim();
        if (base.isBlank() || resolvedNickname.isBlank()) {
            return base;
        }
        return base.replace(NICKNAME_MARKER, resolvedNickname);
    }

    public String emitEmotionShare(EmotionState companionEmotion, int trustLevel) {
        if (trustLevel < EMOTION_SHARE_TRUST_THRESHOLD) {
            return "";
        }
        EmotionState resolvedEmotion = companionEmotion == null ? EmotionState.CALM : companionEmotion;
        String fallback = "relationship:emotion_share:" + resolvedEmotion.name().toLowerCase(java.util.Locale.ROOT);
        return ResponseTemplateLoader.getWithEmotion("relationship.emotion_share", fallback, resolvedEmotion);
    }

    public String emitDailyRelationshipSummary(int trustDelta) {
        String key = trustDelta > 0
            ? "relationship.daily_summary.positive"
            : trustDelta < 0 ? "relationship.daily_summary.negative" : "relationship.daily_summary.neutral";
        String fallback = "relationship:daily_summary:" + (trustDelta > 0 ? "up" : trustDelta < 0 ? "down" : "steady");
        return ResponseTemplateLoader.get(key, ResponseTemplateLoader.get("relationship.daily_summary.steady", fallback)) + "|delta=" + trustDelta;
    }

    public java.util.Optional<String> emitSecretShare(int trustLevel) {
        if (trustLevel < SECRET_SHARE_TRUST_THRESHOLD) {
            return java.util.Optional.empty();
        }
        String response = ResponseTemplateLoader.get("relationship.secret_share", "dialogue:relationship:secret_share");
        return response.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(response);
    }

    public java.util.Optional<String> emitPromise(int trustLevel, String context) {
        if (trustLevel < PROMISE_TRUST_THRESHOLD) {
            return java.util.Optional.empty();
        }
        String normalizedContext = context == null || context.isBlank() ? "general" : context.trim().toLowerCase(java.util.Locale.ROOT);
        String fallback = "dialogue:relationship:promise:" + normalizedContext;
        String response = ResponseTemplateLoader.get("relationship.promise." + normalizedContext, ResponseTemplateLoader.get("relationship.promise", fallback));
        return response.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(response);
    }

    public java.util.Optional<String> emitAnniversary(long totalInteractions, int trustLevel) {
        if (trustLevel < 40 || totalInteractions < 25L) {
            return java.util.Optional.empty();
        }
        String tier = totalInteractions >= 150L ? "deep" : totalInteractions >= 75L ? "warm" : "early";
        String fallback = "dialogue:relationship:anniversary:" + tier + ":count=" + totalInteractions;
        return java.util.Optional.of(ResponseTemplateLoader.get("relationship.anniversary." + tier, fallback));
    }

    public java.util.Optional<String> emitPreferenceInsight(String preferenceKey, int trustLevel) {
        if (trustLevel < 35 || preferenceKey == null || preferenceKey.isBlank()) {
            return java.util.Optional.empty();
        }
        String normalized = preferenceKey.trim().toLowerCase(java.util.Locale.ROOT);
        String fallback = "dialogue:relationship:preference:" + normalized;
        return java.util.Optional.of(ResponseTemplateLoader.get("relationship.preference", fallback) + "|preference=" + normalized);
    }

    public java.util.Optional<String> emitGiftPreferenceReaction(String itemId, double reactionScore, int trustLevel) {
        if (itemId == null || itemId.isBlank() || trustLevel < 35) {
            return java.util.Optional.empty();
        }
        String normalized = itemId.trim().toLowerCase(java.util.Locale.ROOT);
        String key = isFlowerItem(normalized)
            ? "relationship.gift.flower"
            : reactionScore >= 3.0D ? "relationship.gift.favorite" : "relationship.gift.normal";
        String fallback = "dialogue:relationship:gift_preference:" + normalized + ":score=" + String.format(java.util.Locale.ROOT, "%.1f", reactionScore);
        return java.util.Optional.of(ResponseTemplateLoader.get(key, fallback) + "|item=" + normalized);
    }

    public java.util.Optional<String> emitJukeboxMoment(String contextCode, int trustLevel, boolean night) {
        if (trustLevel < 30) {
            return java.util.Optional.empty();
        }
        String normalized = contextCode == null ? "" : contextCode.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.isBlank() && !night) {
            return java.util.Optional.empty();
        }
        String key = night ? "relationship.jukebox.night" : "relationship.jukebox";
        String fallback = "dialogue:relationship:jukebox:" + (night ? "night" : "shared");
        return java.util.Optional.of(ResponseTemplateLoader.get(key, fallback));
    }

    public java.util.Optional<String> emitRevengeVow(int betrayalCount, int trustLevel) {
        if (betrayalCount <= 0 || trustLevel < 20) {
            return java.util.Optional.empty();
        }
        String tier = betrayalCount >= 3 ? "escalated" : "steady";
        String fallback = "dialogue:relationship:revenge:" + tier + ":count=" + betrayalCount;
        return java.util.Optional.of(ResponseTemplateLoader.get("relationship.revenge." + tier, fallback));
    }

    public String emitStatsSummary(RelationshipStatsTracker statsTracker, RelationshipState state) {
        String stats = statsTracker == null ? "relationship:stats:none" : statsTracker.generateStatusCode();
        String relation = state == null ? "relationship:trust=0" : state.statusCode();
        return ResponseTemplateLoader.get("relationship.stats", stats + "|" + relation);
    }

    public String emitDistanceReaction(double distance, boolean movingAway, boolean turnedAway, int trustLevel) {
        String key = turnedAway
            ? "relationship.distance.back_turned"
            : movingAway ? "relationship.distance.away" : distance > 12.0D ? "relationship.distance.far" : "relationship.distance.near";
        String fallback = "dialogue:relationship:distance=" + String.format(java.util.Locale.ROOT, "%.1f", distance);
        return ResponseTemplateLoader.getWithRelation(key, fallback, trustLevel);
    }

    private static int variant(int seed) {
        return Math.floorMod(seed, RELATIONSHIP_VARIANTS) + 1;
    }

    private static double normalizeTrust(double trustLevel) {
        if (trustLevel <= 0.0D) {
            return 0.0D;
        }
        if (trustLevel <= 1.0D) {
            return trustLevel;
        }
        return Math.min(1.0D, trustLevel / 100.0D);
    }

    private static String relationKey(double trustLevel) {
        double normalizedTrust = normalizeTrust(trustLevel);
        if (normalizedTrust >= TRUST_HIGH) {
            return "secret";
        }
        if (normalizedTrust >= TRUST_MID) {
            return "warm";
        }
        if (normalizedTrust >= TRUST_LOW) {
            return "friendly";
        }
        return "formal";
    }

    private static boolean isFlowerItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return false;
        }
        return itemId.contains(FLOWER_ITEM_MARKER)
            || itemId.contains(TULIP_ITEM_MARKER)
            || itemId.contains(ROSE_ITEM_MARKER)
            || itemId.contains(DANDELION_ITEM_MARKER);
    }
}
