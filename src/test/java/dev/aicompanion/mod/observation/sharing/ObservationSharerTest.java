package dev.aicompanion.mod.observation.sharing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ObservationSharerTest {
    private final ObservationSharer sharer = new ObservationSharer();

    @Test
    void shareFormatsCode() {
        assertEquals("observation:shared:type=enemy:details=zombie_north", sharer.share("enemy", "zombie_north"));
    }

    @Test
    void cooldownAllowsLateShare() {
        assertTrue(sharer.canShare(101L, 0L));
    }

    @Test
    void cooldownBlocksEarlyShare() {
        assertFalse(sharer.canShare(50L, 0L));
    }

    @Test
    void summaryJsonIncludesRecentObservations() {
        assertEquals(
            "{\"observations\":[\"a\",\"b\"],\"count\":2}",
            sharer.getSummaryJson(java.util.List.of("a", "b"))
        );
    }
}
