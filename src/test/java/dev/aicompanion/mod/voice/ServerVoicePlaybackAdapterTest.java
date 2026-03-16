package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class ServerVoicePlaybackAdapterTest {
    @Test
    void replacingActiveHandleReturnsPreviousHandle() {
        ServerVoicePlaybackAdapter adapter = new ServerVoicePlaybackAdapter();
        UUID playerId = UUID.randomUUID();
        FakeHandle first = new FakeHandle();
        FakeHandle second = new FakeHandle();

        StreamingSpeechHandle previous = adapter.replaceActiveHandle(playerId, first);
        assertSame(null, previous);
        previous = adapter.replaceActiveHandle(playerId, second);

        assertSame(first, previous);
        assertTrue(adapter.isCurrentHandle(playerId, second));
        assertFalse(adapter.isCurrentHandle(playerId, first));
    }

    @Test
    void clearIfCurrentOnlyClearsMatchingHandle() {
        ServerVoicePlaybackAdapter adapter = new ServerVoicePlaybackAdapter();
        UUID playerId = UUID.randomUUID();
        FakeHandle first = new FakeHandle();
        FakeHandle second = new FakeHandle();
        adapter.replaceActiveHandle(playerId, first);

        adapter.clearIfCurrent(playerId, second);
        assertTrue(adapter.isCurrentHandle(playerId, first));

        adapter.clearIfCurrent(playerId, first);
        assertFalse(adapter.isCurrentHandle(playerId, first));
    }

    private static final class FakeHandle implements StreamingSpeechHandle {
        @Override
        public boolean isStreaming() {
            return true;
        }

        @Override
        public void cancel() {
        }
    }
}