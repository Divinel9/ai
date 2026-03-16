package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class IntentDrivenDialogueSystem implements DialogueSystem {
    private final DialogueManager dialogueManager;

    public IntentDrivenDialogueSystem(DialogueInterpreter interpreter, DialogueStateUpdater stateUpdater, ResponseGenerationAdapter responseGenerator) {
        this.dialogueManager = new DialogueManager(interpreter, new DialogueIntentExecutor(stateUpdater, responseGenerator));
    }

    @Override
    public void handlePlayerChat(CompanionEntity companion, ServerPlayerEntity player, String message) {
        this.dialogueManager.handle(companion, player, message);
    }
}
