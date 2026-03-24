package dev.aicompanion.mod.memory;

public final class MemoryNarrativeBuilder {
    public NarrativeReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new NarrativeReport(0, 0, "memory:narrative:diary=0:adventure=0:mood=unknown");
        }
        long safeTick = Math.max(0L, currentTick);
        long dayStart = safeTick - (safeTick % 24000L);
        long dayEnd = dayStart + 23999L;
        String diary = memorySystem.generateDailyDiary(dayStart, dayEnd);
        String adventure = memorySystem.summarizeAdventure(3, safeTick);
        String statusCode = "memory:narrative:diary=" + normalizedLength(diary)
            + ":adventure=" + normalizedLength(adventure)
            + ":mood=" + normalize(memorySystem.getCurrentMood());
        return new NarrativeReport(normalizedLength(diary), normalizedLength(adventure), statusCode);
    }

    private int normalizedLength(String value) {
        return value == null ? 0 : Math.max(0, Math.min(999, value.length()));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }

    public record NarrativeReport(int diaryLength, int adventureLength, String statusCode) {
        public NarrativeReport {
            diaryLength = Math.max(0, diaryLength);
            adventureLength = Math.max(0, adventureLength);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:narrative:diary=0:adventure=0:mood=unknown"
                : statusCode;
        }
    }
}
