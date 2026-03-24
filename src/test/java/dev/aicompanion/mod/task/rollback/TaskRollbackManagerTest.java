package dev.aicompanion.mod.task.rollback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskRollbackManagerTest {
    private final TaskRollbackManager manager = new TaskRollbackManager();

    @Test
    void rollbackRestoresLatestState() {
        manager.saveCheckpoint("build", Map.of("phase", "walls"));
        assertEquals("walls", manager.rollback("build").orElseThrow().get("phase"));
    }

    @Test
    void rollbackWithoutCheckpointIsEmpty() {
        assertTrue(manager.rollback("build").isEmpty());
    }

    @Test
    void oldCheckpointsAreTrimmed() {
        for (int i = 0; i < 6; i++) {
            manager.saveCheckpoint("build", Map.of("index", i));
        }
        assertEquals(5, countAvailable());
    }

    private int countAvailable() {
        int count = 0;
        while (manager.rollback("build").isPresent()) {
            count++;
        }
        return count;
    }
}
