package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.CompanionMemoryStore;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;

public final class DialogueManager {
    private final DialogueInterpreter interpreter;
    private final DialogueIntentExecutor executor;
    private final CompanionMemoryStore memoryStore = new CompanionMemoryStore();
    private final ContextResolver contextResolver = new ContextResolver();

    public DialogueManager(DialogueInterpreter interpreter, DialogueIntentExecutor executor) {
        this.interpreter = interpreter;
        this.executor = executor;
    }

    public void handle(CompanionEntity companion, ServerPlayerEntity player, String message) {
        handle(new DialogueContext(companion, player, message));
    }

    public void handle(DialogueContext context) {
        CompanionEntity companion = context == null ? null : context.companion();
        ServerPlayerEntity player = context == null ? null : context.player();
        if (companion == null || player == null) {
            return;
        }
        enrichDialogueContext(companion);
        DialogueIntent intent = this.interpreter.interpret(context);
        this.executor.execute(companion, player, context.message(), intent);
    }

    public List<String> retrieveDialogueContext(CompanionEntity companion, int limit) {
        return this.memoryStore.retrievePlanningContext(companion, limit);
    }

    private void enrichDialogueContext(CompanionEntity companion) {
        List<String> context = this.contextResolver.recentDialogueRuntimeContext(companion, retrieveDialogueContext(companion, 4), 10);
        if (!context.isEmpty()) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(String.join(" | ", context));
        }
    }
}
