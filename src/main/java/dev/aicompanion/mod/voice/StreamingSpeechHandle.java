package dev.aicompanion.mod.voice;

public interface StreamingSpeechHandle {
    boolean isStreaming();

    void cancel();
}
