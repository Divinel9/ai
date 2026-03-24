package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * 자율 행동 Level 3: 자발적 제안.
 * idle 상태에서 주변 상황을 보고 플레이어에게 유용한 정보를 status code로 전달.
 */
public final class AutonomousSuggestion {
    private static final int SUGGESTION_COOLDOWN_TICKS = 400;
    private static final int VILLAGER_VILLAGE_THRESHOLD = 5;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null) {
            return;
        }

        String suggestion = evaluate(snapshot);
        if (!suggestion.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(suggestion);
            this.cooldown = SUGGESTION_COOLDOWN_TICKS;
        }
    }

    static String evaluate(CompanionPerceptionSnapshot snapshot) {
        if (snapshot.nearbyVillagerCount() >= VILLAGER_VILLAGE_THRESHOLD) {
            return "suggest:village_nearby:villagers=" + snapshot.nearbyVillagerCount();
        }
        if (snapshot.nearbyDroppedItemCount() > 3) {
            return "suggest:items_on_ground:count=" + snapshot.nearbyDroppedItemCount();
        }
        if (snapshot.nearbyCropBlocks() > 0 && snapshot.nearestCropPos().isPresent()) {
            return "suggest:crops_ready";
        }
        if (snapshot.isNight() && snapshot.nearbyHostileCount() == 0 && !snapshot.isCompanionLowHealth()) {
            return "suggest:safe_night";
        }
        if (snapshot.nearbyContainerBlocks() > 0 && snapshot.nearestContainerPos().isPresent()) {
            return "suggest:container_nearby";
        }
        return "";
    }

    public void reset() {
        this.cooldown = 0;
    }
}
