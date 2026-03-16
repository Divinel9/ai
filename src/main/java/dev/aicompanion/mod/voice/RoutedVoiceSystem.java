package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.CompanionInteractionRuntime;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.server.network.ServerPlayerEntity;

public final class RoutedVoiceSystem implements VoiceSystem {
    private static final int IDEAL_TTS_LENGTH = 72;
    private static final int HARD_TTS_LIMIT = 96;
    private static final int LOW_LATENCY_IDEAL_TTS_LENGTH = 40;
    private static final int LOW_LATENCY_HARD_TTS_LIMIT = 56;
    private static final long DUPLICATE_REPLY_COOLDOWN_MS = 1600L;
    private static final TextToSpeechProvider NO_OP_TTS = request -> new StreamingSpeechHandle() {
        @Override
        public boolean isStreaming() {
            return false;
        }

        @Override
        public void cancel() {
        }
    };
    private static final VoicePlaybackAdapter NO_OP_PLAYBACK = (companion, handle) -> {
    };

    private final SpeechToTextProvider speechToText;
    private final TextToSpeechProvider textToSpeech;
    private final VoicePlaybackAdapter playbackAdapter;
    private final ConcurrentMap<UUID, RecentVoiceReply> recentRepliesByPlayer = new ConcurrentHashMap<>();

    public RoutedVoiceSystem() {
        this(rawAudioPcm -> Optional.empty(), NO_OP_TTS, NO_OP_PLAYBACK);
    }

    public RoutedVoiceSystem(SpeechToTextProvider speechToText, TextToSpeechProvider textToSpeech, VoicePlaybackAdapter playbackAdapter) {
        this.speechToText = speechToText;
        this.textToSpeech = textToSpeech;
        this.playbackAdapter = playbackAdapter;
    }

    @Override
    public SpeechToTextProvider speechToText() {
        return this.speechToText;
    }

    @Override
    public TextToSpeechProvider textToSpeech() {
        return this.textToSpeech;
    }

    @Override
    public VoicePlaybackAdapter playbackAdapter() {
        return this.playbackAdapter;
    }

    @Override
    public Optional<SpeechInput> acceptPlayerAudio(ServerPlayerEntity player, byte[] rawAudioPcm) {
        Optional<SpeechInput> transcript = this.speechToText.transcribe(rawAudioPcm)
            .flatMap(VoiceTranscriptSanitizer::sanitize);
        transcript.ifPresent(value -> acceptTranscript(player, value));
        return transcript;
    }

    @Override
    public boolean acceptTranscript(ServerPlayerEntity player, SpeechInput input) {
        Optional<SpeechInput> sanitized = VoiceTranscriptSanitizer.sanitize(input);
        if (sanitized.isEmpty()) {
            return false;
        }

        SpeechInput speechInput = sanitized.get();
        AiCompanionMod.LOGGER.info(
            "Voice transcript accepted: player={}, locale={}, confidence= {}",
            player.getName().getString(),
            speechInput.locale(),
            speechInput.confidence()
        );
        return CompanionInteractionRuntime.handleVoiceTranscript(player, speechInput.transcript());
    }

    @Override
    public void queueReply(CompanionEntity companion, ServerPlayerEntity player, String text, boolean lowLatencyPreferred) {
        if (text == null || text.isBlank()) {
            return;
        }

        String playbackText = shortenForSpeech(text, lowLatencyPreferred);
        long now = System.currentTimeMillis();
        RecentVoiceReply previous = this.recentRepliesByPlayer.get(player.getUuid());
        if (shouldSuppressDuplicateReply(previous, playbackText, now)) {
            return;
        }
        this.recentRepliesByPlayer.put(player.getUuid(), new RecentVoiceReply(playbackText, now));
        StreamingSpeechHandle handle = this.textToSpeech.synthesizeStreaming(
            new VoiceReplyRequest(companion, player, playbackText, "ko-KR", lowLatencyPreferred)
        );
        this.playbackAdapter.play(companion, handle);
    }

    static String shortenForSpeechForTest(String text) {
        return shortenForSpeech(text, false);
    }

    static String shortenForSpeechForTest(String text, boolean lowLatencyPreferred) {
        return shortenForSpeech(text, lowLatencyPreferred);
    }

    static boolean shouldSuppressDuplicateReplyForTest(String previousText, long previousAt, String nextText, long now) {
        RecentVoiceReply previous = previousText == null ? null : new RecentVoiceReply(previousText, previousAt);
        return shouldSuppressDuplicateReply(previous, nextText, now);
    }

    private static boolean shouldSuppressDuplicateReply(RecentVoiceReply previous, String nextText, long now) {
        if (previous == null || nextText == null || nextText.isBlank()) {
            return false;
        }
        return previous.text().equals(nextText)
            && now >= previous.recordedAtMillis()
            && now - previous.recordedAtMillis() <= DUPLICATE_REPLY_COOLDOWN_MS;
    }

    private static String shortenForSpeech(String text, boolean lowLatencyPreferred) {
        int idealLength = lowLatencyPreferred ? LOW_LATENCY_IDEAL_TTS_LENGTH : IDEAL_TTS_LENGTH;
        int hardLimit = lowLatencyPreferred ? LOW_LATENCY_HARD_TTS_LIMIT : HARD_TTS_LIMIT;
        String normalized = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= idealLength) {
            return normalized;
        }

        int sentenceEnd = findSentenceBoundary(normalized, 0, hardLimit);
        if (sentenceEnd > 0 && sentenceEnd <= hardLimit) {
            return normalized.substring(0, sentenceEnd).trim();
        }

        int clauseEnd = findClauseBoundary(normalized, idealLength, hardLimit);
        if (clauseEnd > 0) {
            return normalized.substring(0, clauseEnd).trim();
        }

        int whitespace = findWhitespaceBoundary(normalized, idealLength, hardLimit);
        if (whitespace > 0) {
            return normalized.substring(0, whitespace).trim();
        }

        return normalized.substring(0, Math.min(normalized.length(), hardLimit)).trim();
    }

    private static int findSentenceBoundary(String text, int start, int limit) {
        int upperBound = Math.min(text.length(), limit);
        for (int i = Math.max(0, start); i < upperBound; i++) {
            char current = text.charAt(i);
            if (current == '.' || current == '!' || current == '?' || current == '\u3002' || current == '\uff01' || current == '\uff1f') {
                return i + 1;
            }
        }
        return -1;
    }

    private static int findClauseBoundary(String text, int start, int limit) {
        int upperBound = Math.min(text.length(), limit);
        for (int i = Math.max(0, start); i < upperBound; i++) {
            char current = text.charAt(i);
            if (current == ',' || current == ';' || current == ':' || current == '\uff0c' || current == '\u3001') {
                return i + 1;
            }
        }
        return -1;
    }

    private static int findWhitespaceBoundary(String text, int start, int limit) {
        int upperBound = Math.min(text.length(), limit);
        for (int i = upperBound - 1; i >= Math.max(0, start); i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private record RecentVoiceReply(String text, long recordedAtMillis) {
    }
}