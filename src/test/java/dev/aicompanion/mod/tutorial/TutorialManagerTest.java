package dev.aicompanion.mod.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class TutorialManagerTest {

    record TutorialStep(String id, String hint, String reward) {}

    static final class TutorialManager {
        private final List<TutorialStep> steps;
        private int currentIndex;
        private final List<String> completedRewards = new ArrayList<>();

        TutorialManager(List<TutorialStep> steps) {
            this.steps = new ArrayList<>(steps);
            this.currentIndex = 0;
        }

        Optional<TutorialStep> currentStep() {
            if (currentIndex >= steps.size()) return Optional.empty();
            return Optional.of(steps.get(currentIndex));
        }

        boolean completeStep(String stepId) {
            Optional<TutorialStep> current = currentStep();
            if (current.isPresent() && current.get().id().equals(stepId)) {
                completedRewards.add(current.get().reward());
                currentIndex++;
                return true;
            }
            return false;
        }

        boolean isFinished() { return currentIndex >= steps.size(); }

        int progress() { return currentIndex; }

        List<String> earnedRewards() { return List.copyOf(completedRewards); }

        Optional<String> currentHint() {
            return currentStep().map(TutorialStep::hint);
        }
    }

    private static final List<TutorialStep> SAMPLE_STEPS = List.of(
        new TutorialStep("move", "Use WASD to move", "5xp"),
        new TutorialStep("interact", "Right-click to interact", "10xp"),
        new TutorialStep("command", "Type a command in chat", "20xp")
    );

    @Test
    void progressesThroughSteps() {
        TutorialManager manager = new TutorialManager(SAMPLE_STEPS);

        assertEquals("move", manager.currentStep().orElseThrow().id());
        assertTrue(manager.completeStep("move"));
        assertEquals("interact", manager.currentStep().orElseThrow().id());
        assertEquals(1, manager.progress());
    }

    @Test
    void cannotSkipSteps() {
        TutorialManager manager = new TutorialManager(SAMPLE_STEPS);

        assertFalse(manager.completeStep("interact"));
        assertEquals(0, manager.progress());
    }

    @Test
    void finishesAndTracksRewards() {
        TutorialManager manager = new TutorialManager(SAMPLE_STEPS);

        manager.completeStep("move");
        manager.completeStep("interact");
        manager.completeStep("command");

        assertTrue(manager.isFinished());
        assertEquals(3, manager.earnedRewards().size());
        assertTrue(manager.currentStep().isEmpty());
    }

    @Test
    void hintReturnsCurrentStepHint() {
        TutorialManager manager = new TutorialManager(SAMPLE_STEPS);

        assertEquals("Use WASD to move", manager.currentHint().orElseThrow());
        manager.completeStep("move");
        assertEquals("Right-click to interact", manager.currentHint().orElseThrow());
    }
}
