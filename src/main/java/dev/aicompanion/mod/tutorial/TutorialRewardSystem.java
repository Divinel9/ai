package dev.aicompanion.mod.tutorial;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.relationship.RelationshipState;

/**
 * Awards small rewards when a tutorial step is completed:
 * increase relationship trust, unlock autonomy levels, trigger celebration dialogue.
 */
public final class TutorialRewardSystem {
    private static final int TRUST_REWARD_SMALL = 3;
    private static final int TRUST_REWARD_MEDIUM = 5;
    private static final int TRUST_REWARD_LARGE = 10;

    private TutorialRewardSystem() {}

    /**
     * Apply rewards for completing a tutorial step.
     *
     * @param step         the completed step
     * @param relationship the companion's relationship state
     * @return a short reward description for dialogue
     */
    public static String applyReward(TutorialStep step, RelationshipState relationship) {
        if (step == null || relationship == null) {
            return "";
        }
        int trustBonus = trustRewardFor(step);
        relationship.onTutorialReward(trustBonus);

        String reward = switch (step) {
            case SUMMON -> "동료와의 여정이 시작되었습니다!";
            case GREETING -> "친밀도가 조금 올랐습니다.";
            case FOLLOW -> "동료가 더 가까이 따라옵니다.";
            case GATHER -> "자원 수집 능력이 해금되었습니다.";
            case COMBAT -> "전투 협력 능력이 향상되었습니다.";
            case BUILD -> "건축 모드가 해금되었습니다.";
            case INVENTORY -> "인벤토리 관리 기능이 해금되었습니다.";
        };
        AiCompanionMod.LOGGER.debug("Tutorial reward applied for step {}: trust +{}", step.name(), trustBonus);
        return reward;
    }

    private static int trustRewardFor(TutorialStep step) {
        return switch (step) {
            case SUMMON, GREETING -> TRUST_REWARD_SMALL;
            case FOLLOW, GATHER -> TRUST_REWARD_MEDIUM;
            case COMBAT, BUILD, INVENTORY -> TRUST_REWARD_LARGE;
        };
    }
}
