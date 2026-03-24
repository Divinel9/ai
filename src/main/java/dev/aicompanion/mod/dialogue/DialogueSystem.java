package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public interface DialogueSystem {
    void handlePlayerChat(CompanionEntity companion, ServerPlayerEntity player, String message);

    default boolean canHandle(String message) {
        return message != null && !message.isBlank();
    }
}
