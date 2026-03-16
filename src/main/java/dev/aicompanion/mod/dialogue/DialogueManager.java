package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.CompanionMemoryStore;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;

public final class DialogueManager {
    private final DialogueInterpreter interpreter;
    private final DialogueIntentExecutor executor;
    private final CompanionMemoryStore memoryStore = new CompanionMemoryStore();

    public DialogueManager(DialogueInterpreter interpreter, DialogueIntentExecutor executor) {
        this.interpreter = interpreter;
        this.executor = executor;
    }

    public void handle(CompanionEntity companion, ServerPlayerEntity player, String message) {
        enrichDialogueContext(companion);
        DialogueIntent intent = this.interpreter.interpret(new DialogueContext(companion, player, message));
        this.executor.execute(companion, player, message, intent);
    }

    public List<String> retrieveDialogueContext(CompanionEntity companion, int limit) {
        return this.memoryStore.retrievePlanningContext(companion, limit);
    }

    private void enrichDialogueContext(CompanionEntity companion) {
        List<String> context = retrieveDialogueContext(companion, 4);
        if (!context.isEmpty()) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(String.join(" | ", context));
        }
    }
}
