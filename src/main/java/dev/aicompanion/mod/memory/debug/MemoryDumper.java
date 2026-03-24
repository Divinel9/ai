package dev.aicompanion.mod.memory.debug;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;

public final class MemoryDumper {
    private MemoryDumper() {
    }

    public static String dumpMemory(MemorySystem memory) {
        if (memory == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (MemoryEvent event : memory.snapshot()) {
            builder.append(event.type().name())
                .append('|')
                .append(event.gameTime())
                .append('|')
                .append(event.summary())
                .append('\n');
        }
        return builder.toString();
    }
}
