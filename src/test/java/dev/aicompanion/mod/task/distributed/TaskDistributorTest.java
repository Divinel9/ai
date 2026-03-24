package dev.aicompanion.mod.task.distributed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskDistributorTest {
    private final TaskDistributor distributor = new TaskDistributor();

    @Test
    void roundRobinBalancesTasks() {
        Map<Integer, List<String>> result = distributor.distribute(List.of("a", "b", "c", "d", "e", "f"), 2);
        assertEquals(3, result.get(0).size());
        assertEquals(3, result.get(1).size());
    }

    @Test
    void overloadCapsAssignment() {
        Map<Integer, List<String>> result = distributor.distribute(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12"), 2);
        assertEquals(5, result.get(0).size());
        assertEquals(5, result.get(1).size());
    }

    @Test
    void zeroCompanionsReturnsEmptyMap() {
        assertTrue(distributor.distribute(List.of("a"), 0).isEmpty());
    }
}
