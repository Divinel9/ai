package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class ResponseMetadataBuilder {
    public static final int METADATA_VERSION = 1;

    public ResponseMetadata build(DialogueContext ctx) {
        return new ResponseMetadata(
            METADATA_VERSION,
            ctx == null || ctx.message() == null ? 0 : ctx.message().length(),
            ctx != null && ctx.player() != null,
            ctx != null && ctx.companion() != null,
            EmotionState.CALM.getStatusCode()
        );
    }

    public record ResponseMetadata(
        int version,
        int messageLength,
        boolean hasPlayer,
        boolean hasCompanion,
        String emotionCode
    ) {
    }
}
