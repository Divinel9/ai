package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;

public final class StateCorruptionDetector {
    public static final int CORRUPTION_CHECK_INTERVAL = 600;

    public Optional<String> detectCorruption(CompanionEntity companion) {
        if (companion == null) {
            return Optional.of("quality:corruption:missing_companion");
        }
        float health = companion.getHealth();
        float maxHealth = Math.max(1.0f, companion.getMaxHealth());
        if (health < 0.0f) {
            return Optional.of("quality:corruption:health=negative");
        }
        if (health > maxHealth) {
            return Optional.of("quality:corruption:health=overflow");
        }
        if (companion.getTaskQueue().isPaused() && companion.getTaskQueue().snapshot().isEmpty()) {
            return Optional.of("quality:corruption:paused_without_tasks");
        }
        if (companion.getBehaviorSettings().getLastWorkCycleSummary().isBlank()
            && companion.getTaskQueue().lastTerminalTask().isPresent()) {
            return Optional.of("quality:corruption:missing_terminal_summary");
        }
        return Optional.empty();
    }
}
