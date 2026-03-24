package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ResourceAcquisitionPlannerTest {

    @Test
    void testAcquisitionPlanning() {
        ResourceAcquisitionPlanner planner = new ResourceAcquisitionPlanner();

        assertEquals("gather:acquire:item=diamond:count=3:method=" + ResourceAcquisitionPlanner.METHOD_MINE, planner.planAcquisition("diamond", 3));
        assertEquals("gather:acquire:item=oak_log:count=16:method=" + ResourceAcquisitionPlanner.METHOD_CHOP, planner.planAcquisition("oak_log", 16));
        assertEquals("gather:acquire:item=torch:count=8:method=" + ResourceAcquisitionPlanner.METHOD_CRAFT, planner.planAcquisition("torch", 8));
        assertEquals("gather:acquire:item=book:count=1:method=" + ResourceAcquisitionPlanner.METHOD_TRADE, planner.planAcquisition("book", 1));
    }
}
