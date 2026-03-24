package dev.aicompanion.mod.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.AggressionLevel;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;

final class ActionRegistryCombatParamsTest {
    @Test
    void resolvesAggressionSlotsIntoBehaviorLevels() {
        assertEquals(AggressionLevel.AGGRESSIVE, ActionRegistry.resolveAggression("high").orElseThrow());
        assertEquals(AggressionLevel.DEFENSIVE, ActionRegistry.resolveAggression("low").orElseThrow());
        assertEquals(AggressionLevel.BALANCED, ActionRegistry.resolveAggression("balanced").orElseThrow());
        assertTrue(ActionRegistry.resolveAggression("").isEmpty());
    }

    @Test
    void normalizesCombatPriorityModes() {
        assertEquals("ranged", ActionRegistry.normalizeCombatPriorityMode("projectile"));
        assertEquals("ranged", ActionRegistry.normalizeCombatPriorityMode("ranged"));
        assertEquals("", ActionRegistry.normalizeCombatPriorityMode(""));
    }

    @Test
    void resolvesFollowOffsetAnchorsRelativeToFacing() {
        assertEquals(
            new BlockPos(-3, 64, 0),
            ActionRegistry.resolveFollowOffsetAnchor(new BlockPos(0, 64, 0), Direction.NORTH, "left", 3)
        );
        assertEquals(
            new BlockPos(0, 64, 2),
            ActionRegistry.resolveFollowOffsetAnchor(new BlockPos(0, 64, 0), Direction.NORTH, "back", 2)
        );
    }

    @Test
    void resolvesDirectionalExploreAnchors() {
        assertEquals(new BlockPos(0, 70, -30), ActionRegistry.resolveDirectionalExploreAnchor(new BlockPos(0, 70, 0), "north", 30));
        assertEquals(new BlockPos(12, 70, 0), ActionRegistry.resolveDirectionalExploreAnchor(new BlockPos(0, 70, 0), "east", 12));
        assertEquals("", ActionRegistry.normalizeExploreDirection("up"));
        assertEquals("cave", ActionRegistry.normalizeExploreSearchTarget("mine"));
    }

    @Test
    void normalizesWaitConditionAndFindsNearestBed() {
        assertEquals("weather_clear", ActionRegistry.normalizeWaitCondition("weather_clear"));
        assertEquals("", ActionRegistry.normalizeWaitCondition("sunrise"));
        assertEquals(
            new BlockPos(2, 64, 2),
            ActionRegistry.findNearestBedForTest(List.of(new BlockPos(8, 64, 8), new BlockPos(2, 64, 2)), new BlockPos(0, 64, 0))
        );
        assertNull(ActionRegistry.findNearestBedForTest(List.of(), new BlockPos(0, 64, 0)));
    }
}
