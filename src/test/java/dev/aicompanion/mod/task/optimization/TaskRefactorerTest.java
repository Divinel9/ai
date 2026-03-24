package dev.aicompanion.mod.task.optimization;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.evaluation.TaskScore;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskRefactorerTest {
    private final TaskRefactorer refactorer = new TaskRefactorer();

    @Test
    void lowAverageRequestsRefactor() {
        assertTrue(refactorer.shouldRefactor(30.0D));
    }

    @Test
    void healthyAverageDoesNotRefactor() {
        assertFalse(refactorer.shouldRefactor(60.0D));
    }

    @Test
    void repeatedFailuresRecommendChange() {
        List<String> suggestions = refactorer.detectInefficiency(List.of(
            new TaskScore("a", 10, "F", false),
            new TaskScore("b", 20, "F", false),
            new TaskScore("c", 15, "F", false)
        ));
        assertTrue(suggestions.contains("task:refactor:change_recommended"));
    }
}
