package dev.aicompanion.mod.memory;

public final class MemoryPlayerCommandLog {
    public String build(MemorySystem memorySystem) {
        int commands = MemoryAdvancedReportSupport.typeCount(memorySystem, MemoryEventType.COMMAND) + MemoryAdvancedReportSupport.countByTokens(memorySystem, "command", "player_action");
        return "memory:player_command_log:commands=" + commands + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "command", "player_action") + ":positions=" + MemoryAdvancedReportSupport.uniquePositions(memorySystem, "command", "player_action");
    }
}
