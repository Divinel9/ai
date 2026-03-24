package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class MemoryAssociationTrigger {
    public static final int ASSOCIATION_SPATIAL_RADIUS = 20;
    public static final int ASSOCIATION_MAX_RESULTS = 3;
    public static final double TRIGGER_RADIUS = 16.0D;
    public static final int MAX_TRIGGERED = 5;
    public static final String TOPIC_REMEMBER_COMBAT = "topic.remember_combat";
    public static final String TOPIC_REMEMBER_BUILD = "topic.remember_build";
    public static final String TOPIC_REMEMBER_DISCOVER = "topic.remember_discover";
    private static final String TOPIC_REMEMBER_GATHER = "topic.remember_gather";
    private List<MemoryEvent> memories = List.of();

    public List<MemoryEvent> triggerAssociation(List<MemoryEvent> memories, String currentContext, BlockPos currentPos) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        String context = currentContext == null ? "" : currentContext.toLowerCase(Locale.ROOT);
        return memories.stream()
            .filter(event -> matchesContext(event, context) || isNearby(event, currentPos))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(ASSOCIATION_MAX_RESULTS)
            .toList();
    }

    public String convertToDialogueTopic(MemoryEvent associatedMemory) {
        if (associatedMemory == null) {
            return "";
        }
        String summary = associatedMemory.summary() == null ? "" : associatedMemory.summary().toLowerCase(Locale.ROOT);
        if (summary.contains("combat") || summary.contains("danger") || associatedMemory.type() == MemoryEventType.HAZARD || associatedMemory.type() == MemoryEventType.COMBAT) {
            return TOPIC_REMEMBER_COMBAT;
        }
        if (summary.contains("build") || summary.contains("shelter") || summary.contains("structure")) {
            return TOPIC_REMEMBER_BUILD;
        }
        if (summary.contains("discover") || summary.contains("poi") || associatedMemory.type() == MemoryEventType.POINT_OF_INTEREST) {
            return TOPIC_REMEMBER_DISCOVER;
        }
        return TOPIC_REMEMBER_GATHER;
    }

    private boolean matchesContext(MemoryEvent event, String context) {
        if (event == null || context.isBlank()) {
            return false;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        return summary.contains(context);
    }

    private boolean isNearby(MemoryEvent event, BlockPos currentPos) {
        return event != null
            && event.position() != null
            && currentPos != null
            && event.position().isWithinDistance(currentPos, ASSOCIATION_SPATIAL_RADIUS);
    }

    public void updateMemories(List<MemoryEvent> memories) {
        this.memories = memories == null ? List.of() : List.copyOf(memories);
    }

    public List<MemoryEvent> checkTriggers(String currentContext, BlockPos currentPos) {
        return triggerAssociation(this.memories, currentContext, currentPos).stream()
            .limit(MAX_TRIGGERED)
            .toList();
    }
}
