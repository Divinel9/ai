package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.runtime.ReflectiveSubsystemSupport;
import dev.aicompanion.mod.runtime.ReflectiveSubsystemSupport.SubsystemEntry;
import java.util.List;

public final class MemorySubsystemIntegrator {
    private static final String MEMORY_PACKAGE = "dev.aicompanion.mod.memory";
    private final List<SubsystemEntry> rootSubsystems = ReflectiveSubsystemSupport.entries(
        MEMORY_PACKAGE,
        "EnvironmentLearningEngine",
        "MemoryDreamProcessor",
        "MemorySemanticSearch",
        "MemorySpatialIndex",
        "MemoryTemporalPattern",
        "MemoryTimelineBuilder",
        "SocialLearningEngine"
    );

    public void tick(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return;
        }
        for (SubsystemEntry entry : this.rootSubsystems) {
            try {
                ReflectiveSubsystemSupport.invoke(
                    entry,
                    currentTick,
                    memorySystem,
                    memorySystem.snapshot(),
                    memorySystem.snapshotPointsOfInterest()
                );
            } catch (Exception ignored) {
            }
        }
    }
}
