package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeEconomicMilestonesTest {
    @Test
    void testCheckMilestone() {
        TradeEconomicMilestones milestones = new TradeEconomicMilestones();

        assertTrue(milestones.checkMilestone("first_trade", Map.of("trades", 1)));
        assertEquals("trade:milestone:id=first_trade:completed=true", milestones.emitCode("first_trade", true));
    }
}
