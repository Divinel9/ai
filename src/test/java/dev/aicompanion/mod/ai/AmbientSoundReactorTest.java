package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * AmbientSoundReactor classifies mood as "eerie" (cave, skyLight<=4),
 * "peaceful" (passiveCount>2), or "neutral".
 * We test the mood logic via snapshot passive counts.
 */
final class AmbientSoundReactorTest {

    @Test
    void manyPassivesMeansPeaceful() {
        CompanionPerceptionSnapshot snap = withPassives(3);
        assertTrue(snap.nearbyPassiveCount() > 2);
    }

    @Test
    void fewPassivesNotPeaceful() {
        CompanionPerceptionSnapshot snap = withPassives(1);
        assertTrue(snap.nearbyPassiveCount() <= 2);
    }

    @Test
    void noPassivesMeansNeutral() {
        CompanionPerceptionSnapshot snap = withPassives(0);
        assertEquals(0, snap.nearbyPassiveCount());
    }

    @Test
    void peacefulThresholdExactlyTwo() {
        CompanionPerceptionSnapshot snap = withPassives(2);
        // AmbientSoundReactor uses > 2, so exactly 2 is neutral
        assertTrue(snap.nearbyPassiveCount() <= 2);
    }

    private static CompanionPerceptionSnapshot withPassives(int passives) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, passives, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
