package dev.aicompanion.mod.memory;

public final class MemoryRelationshipJournal {
    public RelationshipReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new RelationshipReport(0, "unknown", "memory:relationship:changes=0:mood=unknown:latest=none");
        }
        int changes = 0;
        String latest = "none";
        for (MemoryEvent event : memorySystem.snapshot()) {
            if (event.type() == MemoryEventType.RELATIONSHIP_CHANGE) {
                changes++;
                latest = event.summary().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
            }
        }
        String mood = memorySystem.getCurrentMood().isBlank() ? "unknown" : memorySystem.getCurrentMood().toLowerCase(java.util.Locale.ROOT);
        String statusCode = "memory:relationship:changes=" + changes
            + ":mood=" + mood
            + ":latest=" + latest;
        return new RelationshipReport(changes, mood, statusCode);
    }

    public record RelationshipReport(int changes, String mood, String statusCode) {
        public RelationshipReport {
            changes = Math.max(0, changes);
            mood = mood == null || mood.isBlank() ? "unknown" : mood;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:relationship:changes=0:mood=unknown:latest=none"
                : statusCode;
        }
    }
}
