package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public record VoiceReplyRequest(
    CompanionEntity companion,
    ServerPlayerEntity player,
    String text,
    String locale,
    boolean lowLatencyPreferred
) {
}
