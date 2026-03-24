package dev.aicompanion.mod.voice;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class GeneratedSpeechHandle implements StreamingSpeechHandle {
    private final UUID playerUuid;
    private final CompletableFuture<SpeechAudio> future;
    private final String intendedText;

    public GeneratedSpeechHandle(UUID playerUuid, CompletableFuture<SpeechAudio> future) {
        this(playerUuid, future, null);
    }

    public GeneratedSpeechHandle(UUID playerUuid, CompletableFuture<SpeechAudio> future, String intendedText) {
        this.playerUuid = playerUuid;
        this.future = future;
        this.intendedText = intendedText;
    }

    public UUID playerUuid() {
        return this.playerUuid;
    }

    public CompletableFuture<SpeechAudio> future() {
        return this.future;
    }

    public String intendedText() {
        return this.intendedText;
    }

    @Override
    public boolean isStreaming() {
        return !this.future.isDone();
    }

    @Override
    public void cancel() {
        this.future.cancel(true);
    }

    public record SpeechAudio(
        UUID playerUuid,
        byte[] audioBytes,
        String transcript
    ) {
    }
}