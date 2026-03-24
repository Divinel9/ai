package dev.aicompanion.mod.voice;

public interface StreamingSpeechHandle {
    boolean isStreaming();

    void cancel();

    default boolean isActive() {
        return isStreaming();
    }
}
