package dev.aicompanion.mod.memory;

public final class MemoryConflictDetector {
    public ConflictReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new ConflictReport(0, "none", "memory:conflict:count=0:latest=none");
        }
        int conflicts = 0;
        String latest = "none";
        java.util.Map<String, String> timeline = new java.util.LinkedHashMap<>();
        for (MemoryEvent event : memorySystem.snapshot()) {
            if (event.position() == null) {
                continue;
            }
            String key = event.gameTime() + "@" + event.position().asLong();
            String previous = timeline.putIfAbsent(key, event.summary());
            if (previous != null && !previous.equals(event.summary())) {
                conflicts++;
                latest = key;
            }
        }
        String statusCode = "memory:conflict:count=" + conflicts
            + ":latest=" + latest;
        return new ConflictReport(conflicts, latest, statusCode);
    }

    public record ConflictReport(int count, String latest, String statusCode) {
        public ConflictReport {
            count = Math.max(0, count);
            latest = latest == null || latest.isBlank() ? "none" : latest;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:conflict:count=0:latest=none"
                : statusCode;
        }
    }
}
