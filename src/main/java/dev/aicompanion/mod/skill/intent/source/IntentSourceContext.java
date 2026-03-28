package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import dev.aicompanion.mod.skill.HotState;
import dev.aicompanion.mod.skill.SharedTruth;
import dev.aicompanion.mod.skill.intent.Intent;

import java.util.List;

/**
 * IntentSource에 전달되는 컨텍스트.
 * 각 Source는 이 정보를 기반으로 후보 Intent를 생성한다.
 */
public record IntentSourceContext(
        HotState hotState,
        SharedTruth sharedTruth,
        List<Intent> currentIntents,
        long tick,
        boolean playerNearby,
        double playerDistance,
        boolean isDaytime,
        float companionHealth,
        float companionMaxHealth,
        int foodLevel,
        int inventoryEmptySlots,
        boolean hasHostilesNearby,
        int hostileCount,
        String currentBiome,
        String currentDimension,
        MemoryFacade memoryFacade
) {
    /** memoryFacade 없는 생성자 (하위 호환) */
    public IntentSourceContext(
            HotState hotState, SharedTruth sharedTruth, List<Intent> currentIntents,
            long tick, boolean playerNearby, double playerDistance, boolean isDaytime,
            float companionHealth, float companionMaxHealth, int foodLevel,
            int inventoryEmptySlots, boolean hasHostilesNearby, int hostileCount,
            String currentBiome, String currentDimension) {
        this(hotState, sharedTruth, currentIntents, tick, playerNearby, playerDistance,
                isDaytime, companionHealth, companionMaxHealth, foodLevel, inventoryEmptySlots,
                hasHostilesNearby, hostileCount, currentBiome, currentDimension, null);
    }
}
