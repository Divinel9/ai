package dev.aicompanion.mod.memory;

public final class MemoryEmotionCorrelator {
    public EmotionReport correlate(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new EmotionReport("unknown", 0, 0, "memory:emotion:current=unknown:hazard=0:positive=0");
        }
        int hazardEvents = (int) memorySystem.snapshot().stream()
            .filter(event -> event.type() == MemoryEventType.HAZARD)
            .count();
        int positiveEvents = (int) memorySystem.snapshot().stream()
            .filter(event -> event.importance() >= 3 && event.type() != MemoryEventType.HAZARD)
            .count();
        String currentMood = normalize(memorySystem.getCurrentMood());
        String statusCode = "memory:emotion:current=" + currentMood
            + ":hazard=" + hazardEvents
            + ":positive=" + positiveEvents;
        return new EmotionReport(currentMood, hazardEvents, positiveEvents, statusCode);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }

    public record EmotionReport(String currentMood, int hazardEvents, int positiveEvents, String statusCode) {
        public EmotionReport {
            currentMood = currentMood == null || currentMood.isBlank() ? "unknown" : currentMood;
            hazardEvents = Math.max(0, hazardEvents);
            positiveEvents = Math.max(0, positiveEvents);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:emotion:current=unknown:hazard=0:positive=0"
                : statusCode;
        }
    }
}
