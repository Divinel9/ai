package dev.aicompanion.mod.memory;

public final class MemoryItemTracker {
    public ItemReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new ItemReport(0, 0, "memory:item:mentions=0:gather=0:top=none");
        }
        int mentions = 0;
        int gatherMentions = 0;
        String topItem = "none";
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (MemoryEvent event : memorySystem.snapshot()) {
            String summary = event.summary().toLowerCase(java.util.Locale.ROOT);
            if (summary.contains("item") || summary.contains("picked_up") || summary.contains("gather")) {
                mentions++;
            }
            if (summary.contains("gather") || summary.contains("picked_up")) {
                gatherMentions++;
            }
            for (String token : summary.split("[^a-z0-9_]+")) {
                if (token.endsWith("ore") || token.endsWith("ingot") || token.endsWith("log") || token.endsWith("stone")) {
                    counts.merge(token, 1, Integer::sum);
                }
            }
        }
        if (!counts.isEmpty()) {
            topItem = counts.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse("none");
        }
        String statusCode = "memory:item:mentions=" + mentions
            + ":gather=" + gatherMentions
            + ":top=" + topItem;
        return new ItemReport(mentions, gatherMentions, statusCode);
    }

    public record ItemReport(int mentions, int gatherMentions, String statusCode) {
        public ItemReport {
            mentions = Math.max(0, mentions);
            gatherMentions = Math.max(0, gatherMentions);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:item:mentions=0:gather=0:top=none"
                : statusCode;
        }
    }
}
