package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

final class AutonomousSuggestionTest {

    @Test
    void noSuggestionWhenSafe() {
        String result = AutonomousSuggestion.evaluate(CompanionPerceptionSnapshot.empty());
        assertEquals("", result);
    }

    @Test
    void suggestsItemsOnGround() {
        CompanionPerceptionSnapshot snapshot = new CompanionPerceptionSnapshot(
            List.of(), List.of(), 0, 0, 0, 5, 0, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, 5.0, true, Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), BlockPos.ORIGIN
        );
        String result = AutonomousSuggestion.evaluate(snapshot);
        assertTrue(result.startsWith("suggest:items_on_ground"));
    }

    @Test
    void suggestsVillageNearby() {
        CompanionPerceptionSnapshot snapshot = new CompanionPerceptionSnapshot(
            List.of(), List.of(), 0, 0, 6, 0, 0, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, 5.0, true, Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), BlockPos.ORIGIN
        );
        String result = AutonomousSuggestion.evaluate(snapshot);
        assertTrue(result.startsWith("suggest:village_nearby"));
    }
}
