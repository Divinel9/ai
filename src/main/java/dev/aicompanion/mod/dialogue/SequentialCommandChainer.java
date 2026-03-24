package dev.aicompanion.mod.dialogue;

import java.util.ArrayList;
import java.util.List;

public final class SequentialCommandChainer {
    static final int MAX_CHAIN_LENGTH = 10;
    static final long CHAIN_TIMEOUT_TICKS = 12000L;

    public List<ChainedCommand> chainCommands(List<String> commands) {
        if (commands == null || commands.isEmpty()) {
            return List.of();
        }
        List<ChainedCommand> chained = new ArrayList<>();
        int limit = Math.min(MAX_CHAIN_LENGTH, commands.size());
        for (int i = 0; i < limit; i++) {
            chained.add(new ChainedCommand(commands.get(i), i, i == 0 ? "" : commands.get(i - 1), CHAIN_TIMEOUT_TICKS));
        }
        return List.copyOf(chained);
    }

    public record ChainedCommand(String command, int index, String dependsOn, long timeoutTicks) {
    }
}
