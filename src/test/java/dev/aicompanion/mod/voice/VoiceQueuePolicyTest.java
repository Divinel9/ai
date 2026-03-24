package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class VoiceQueuePolicyTest {
    @Test
    void discardSkipsNewReplyWhilePlaying() {
        TestSpeechHandle current = new TestSpeechHandle(true);
        RecordingTextToSpeechProvider provider = new RecordingTextToSpeechProvider(new TestSpeechHandle(false));
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), provider, (companion, handle) -> {}, VoiceRuntimeConfig.load());
        UUID playerUuid = UUID.randomUUID();
        system.testInjectCurrentPlayback(playerUuid, current);

        boolean queued = system.queueReplyForTest(playerUuid, "새 응답", false, TtsPriorityContext.NORMAL, VoiceQueuePolicy.DISCARD);

        assertFalse(queued);
        assertTrue(provider.requests.isEmpty());
    }

    @Test
    void overrideCancelsExistingHandle() {
        TestSpeechHandle current = new TestSpeechHandle(true);
        RecordingTextToSpeechProvider provider = new RecordingTextToSpeechProvider(new TestSpeechHandle(false));
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), provider, (companion, handle) -> {}, VoiceRuntimeConfig.load());
        UUID playerUuid = UUID.randomUUID();
        system.testInjectCurrentPlayback(playerUuid, current);

        boolean queued = system.queueReplyForTest(playerUuid, "새 응답", false, TtsPriorityContext.NORMAL, VoiceQueuePolicy.OVERRIDE);

        assertTrue(queued);
        assertTrue(current.cancelled);
        assertEquals(1, provider.requests.size());
    }

    @Test
    void playsImmediatelyWhenNothingIsPlaying() {
        RecordingTextToSpeechProvider provider = new RecordingTextToSpeechProvider(new TestSpeechHandle(false));
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), provider, (companion, handle) -> {}, VoiceRuntimeConfig.load());
        UUID playerUuid = UUID.randomUUID();

        boolean queued = system.queueReplyForTest(playerUuid, "즉시 응답", false, TtsPriorityContext.NORMAL, VoiceQueuePolicy.QUEUE);

        assertTrue(queued);
        assertEquals(1, provider.requests.size());
        assertFalse(system.isCurrentlyPlaying(playerUuid));
    }

    @Test
    void queueingReplyMarksVoiceSystemBusy() {
        RecordingTextToSpeechProvider provider = new RecordingTextToSpeechProvider(new TestSpeechHandle(false));
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), provider, (companion, handle) -> {}, VoiceRuntimeConfig.load());

        system.queueReplyForTest(UUID.randomUUID(), "상태 확인", false, TtsPriorityContext.NORMAL, VoiceQueuePolicy.OVERRIDE);

        assertEquals("voice:system:busy", system.getVoiceSystemStatusForTest());
    }

    @Test
    void greetingRepliesCanBePrefixedWithVoiceGreetingSelectorCode() {
        String playback = RoutedVoiceSystem.applyGreetingVoiceContextForTest(
            15000L,
            EmotionState.CALM,
            10,
            100L,
            "dialogue:greet:evening|dialogue:relationship:formal:v1"
        );

        assertTrue(playback.startsWith("voice:greeting:evening:"));
    }

    @Test
    void combatLimiterCapsCombatReplies() {
        String limited = RoutedVoiceSystem.limitVoiceTextForTest("123456789012345678901234567890", TtsPriorityContext.COMBAT);

        assertTrue(limited.length() <= 20);
    }

    @Test
    void normalLimiterCapsNormalReplies() {
        String limited = RoutedVoiceSystem.limitVoiceTextForTest("x".repeat(100), TtsPriorityContext.NORMAL);

        assertTrue(limited.length() <= 72);
    }

    @Test
    void afraidRepliesCanCarryDangerWarningPrefix() {
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), new RecordingTextToSpeechProvider(new TestSpeechHandle(false)), (companion, handle) -> {}, VoiceRuntimeConfig.load());

        String decorated = system.decorateVoiceContextForTest(0L, EmotionState.AFRAID, 0, 0L, "dialogue:combat:start:v1", UUID.randomUUID());

        assertTrue(decorated.contains("voice:danger_warning:trigger=emotion"));
    }

    @Test
    void boredRepliesCanCarryIdleMumblePrefix() {
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), new RecordingTextToSpeechProvider(new TestSpeechHandle(false)), (companion, handle) -> {}, VoiceRuntimeConfig.load());

        String decorated = system.decorateVoiceContextForTest(400L, EmotionState.BORED, 0, 0L, "dialogue:monologue:idle", UUID.randomUUID());

        assertTrue(decorated.contains("voice:mumble:bored:"));
    }

    @Test
    void decoratedRepliesCarrySpeakingAnimationAndSessionTurnCount() {
        RecordingTextToSpeechProvider provider = new RecordingTextToSpeechProvider(new TestSpeechHandle(false));
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), provider, (companion, handle) -> {}, VoiceRuntimeConfig.load());
        UUID playerUuid = UUID.randomUUID();

        system.queueReplyForTest(playerUuid, "안녕", false, TtsPriorityContext.NORMAL, VoiceQueuePolicy.OVERRIDE);

        String queued = provider.requests.get(0).text();
        assertTrue(queued.contains("voice:animation:nod="));
        assertTrue(queued.contains("voice:session:turns=1"));
        assertTrue(queued.contains("voice:session:active=true"));
        assertTrue(queued.contains("voice:session:last_ms="));
        assertEquals(1, system.voiceSessionTurnsForTest(playerUuid));
    }

    @Test
    void positiveFeedbackRepliesCarrySentimentPrefix() {
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), new RecordingTextToSpeechProvider(new TestSpeechHandle(false)), (companion, handle) -> {}, VoiceRuntimeConfig.load());

        String decorated = system.decorateVoiceContextForTest(0L, EmotionState.CALM, 0, 0L, "정말 잘했어", UUID.randomUUID());

        assertTrue(decorated.contains("voice:feedback:positive"));
    }

    @Test
    void combatRepliesCarryCombatTriggerPrefixes() {
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), new RecordingTextToSpeechProvider(new TestSpeechHandle(false)), (companion, handle) -> {}, VoiceRuntimeConfig.load());

        String start = system.decorateVoiceContextForTest(0L, EmotionState.ALERT, 0, 0L, "dialogue:combat:start:v1", UUID.randomUUID());
        String victory = system.decorateVoiceContextForTest(0L, EmotionState.CALM, 0, 0L, "dialogue:combat:callout:victory", UUID.randomUUID());
        String retreat = system.decorateVoiceContextForTest(0L, EmotionState.AFRAID, 0, 0L, "dialogue:combat:callout:low_health=5", UUID.randomUUID());

        assertTrue(start.contains("voice:combat:engage:"));
        assertTrue(start.contains("voice:combat:start"));
        assertTrue(victory.contains("voice:combat:victory:"));
        assertTrue(retreat.contains("voice:combat:retreat:"));
        assertTrue(retreat.contains("voice:combat:low_health:"));
    }

    @Test
    void discoveryAndCelebrationRepliesCarryDiscoveryPrefixes() {
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), new RecordingTextToSpeechProvider(new TestSpeechHandle(false)), (companion, handle) -> {}, VoiceRuntimeConfig.load());

        String discovery = system.decorateVoiceContextForTest(0L, EmotionState.EXCITED, 0, 0L, "dialogue:discover:item_drop:count=3", UUID.randomUUID());
        String celebration = system.decorateVoiceContextForTest(0L, EmotionState.HAPPY, 0, 0L, "dialogue:task_complete:celebration:total=2", UUID.randomUUID());

        assertTrue(discovery.contains("voice:discovery:rare_item:item=loot"));
        assertTrue(discovery.contains("voice:discovery:rare_item=loot:"));
        assertTrue(celebration.contains("voice:celebration:goal"));
    }

    @Test
    void dangerRepliesCarryDangerLevelPrefixes() {
        RoutedVoiceSystem system = new RoutedVoiceSystem(raw -> Optional.empty(), new RecordingTextToSpeechProvider(new TestSpeechHandle(false)), (companion, handle) -> {}, VoiceRuntimeConfig.load());

        String low = system.decorateVoiceContextForTest(0L, EmotionState.CALM, 0, 0L, "dialogue:weather:thunder_start", UUID.randomUUID());
        String medium = system.decorateVoiceContextForTest(0L, EmotionState.ALERT, 0, 0L, "dialogue:alert:lava:distance=3", UUID.randomUUID());
        String high = system.decorateVoiceContextForTest(0L, EmotionState.AFRAID, 0, 0L, "dialogue:alert:creeper:distance=4", UUID.randomUUID());

        assertTrue(low.contains("voice:danger:level=low"));
        assertTrue(medium.contains("voice:danger:level=medium"));
        assertTrue(high.contains("voice:danger:level=high"));
    }

    private static final class RecordingTextToSpeechProvider implements TextToSpeechProvider {
        private final List<VoiceReplyRequest> requests = new ArrayList<>();
        private final StreamingSpeechHandle nextHandle;

        private RecordingTextToSpeechProvider(StreamingSpeechHandle nextHandle) {
            this.nextHandle = nextHandle;
        }

        @Override
        public StreamingSpeechHandle synthesizeStreaming(VoiceReplyRequest request) {
            this.requests.add(request);
            return this.nextHandle;
        }
    }

    static final class TestSpeechHandle implements StreamingSpeechHandle {
        private final boolean streaming;
        private boolean cancelled;

        TestSpeechHandle(boolean streaming) {
            this.streaming = streaming;
        }

        @Override
        public boolean isStreaming() {
            return this.streaming;
        }

        @Override
        public void cancel() {
            this.cancelled = true;
        }
    }
}
