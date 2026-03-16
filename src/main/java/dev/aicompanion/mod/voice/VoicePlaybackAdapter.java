package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.entity.CompanionEntity;

public interface VoicePlaybackAdapter {
    void play(CompanionEntity companion, StreamingSpeechHandle handle);
}
