package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public record DialogueContext(
    CompanionEntity companion,
    ServerPlayerEntity player,
    String message
) {
}
