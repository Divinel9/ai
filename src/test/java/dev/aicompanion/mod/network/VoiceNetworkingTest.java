package dev.aicompanion.mod.network;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.voice.SpeechInput;
import org.junit.jupiter.api.Test;

final class VoiceNetworkingTest {
    @Test
    void onlyEchoesTranscriptWhenSubtitlesAreEnabled() {
        SpeechInput input = new SpeechInput("동료야 따라와", "ko-KR", 1.0D);

        assertFalse(VoiceNetworking.shouldEchoTranscriptToPlayer(true, input));
        assertFalse(VoiceNetworking.shouldEchoTranscriptToPlayer(false, input));
        assertFalse(VoiceNetworking.shouldEchoTranscriptToPlayer(true, new SpeechInput("   ", "ko-KR", 1.0D)));
    }
}