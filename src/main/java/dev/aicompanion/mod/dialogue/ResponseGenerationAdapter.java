package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public interface ResponseGenerationAdapter {
    String generateReply(CompanionEntity companion, ServerPlayerEntity player, DialogueIntent intent);

    default String generateReplyCode(DialogueIntent intent) {
        return intent == null ? "" : intent.type().name().toLowerCase();
    }
}
