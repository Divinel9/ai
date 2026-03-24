package dev.aicompanion.mod.task.history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanHistoryLoggerTest {
    @Test
    void testSuccessPlanLogged() {
        PlanHistoryLogger logger = new PlanHistoryLogger();
        logger.logPlan(new PlanDag(List.of(new PlanDag.PlanNode("1", "DIG_TERRAIN", "mine")), List.of(), "mine"), PlanHistoryLogger.PlanOutcome.SUCCESS);
        assertEquals(1, logger.getHistory(10).size());
    }
}
