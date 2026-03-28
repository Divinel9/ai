package dev.aicompanion.mod.voice;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.EmotionToneMapper;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class OpenAiTextToSpeechProvider implements TextToSpeechProvider {
    private static final int TTS_MAX_TEXT_LENGTH = 200;
    private static final long LOW_LATENCY_TTS_SKIP_THRESHOLD_MS = 2_500L;
    private static final long LOW_LATENCY_TOTAL_SKIP_THRESHOLD_MS = 4_000L;
    private static final int STREAM_CHUNK_SIZE = TtsBufferManager.CHUNK_SIZE_BYTES;
    private static final ExecutorService TTS_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-tts");
        thread.setDaemon(true);
        return thread;
    });

    private static final List<String> ACK_TEMPLATE_KEYS = List.of(
        "ack.in_flight",
        "ack.standby",
        "ack.apply",
        "ack.check",
        "ack.follow",
        "ack.wait",
        "ack.combat",
        "ack.gather",
        "ack.build",
        "ack.dig",
        "ack.recover",
        "ack.inventory",
        "ack.status"
    );

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();
    private final EmotionVoiceAdapter emotionVoiceAdapter = new EmotionVoiceAdapter();
    private final EmotionVoiceModifier emotionVoiceModifier = new EmotionVoiceModifier();
    private final VoiceCache voiceCache = new VoiceCache();
    private final TtsBufferManager bufferManager = new TtsBufferManager();
    private final AtomicBoolean ackPreSynthesized = new AtomicBoolean(false);

    @Override
    public StreamingSpeechHandle synthesizeStreaming(VoiceReplyRequest request) {
        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();
        if (config.apiKey().isEmpty() || request.text() == null || request.text().isBlank()) {
            return new GeneratedSpeechHandle(resolvePlayerUuid(request), CompletableFuture.completedFuture(null), request.spokenText());
        }
        if (shouldSkipForLowLatency(request, VoiceRuntimeDiagnostics.INSTANCE)) {
            AiCompanionMod.LOGGER.info(
                "Skipping low-latency TTS reply due to recent voice latency: player={}, ttsMs={}, totalMs={}",
                resolvePlayerName(request),
                VoiceRuntimeDiagnostics.INSTANCE.lastTtsLatencyMillis(),
                VoiceRuntimeDiagnostics.INSTANCE.lastVoiceEndToEndMillis()
            );
            return new GeneratedSpeechHandle(resolvePlayerUuid(request), CompletableFuture.completedFuture(null), request.spokenText());
        }

        preSynthesizeAckPhrasesIfNeeded(config);

        long queuedAt = System.currentTimeMillis();
        VoiceRuntimeDiagnostics.INSTANCE.recordTtsQueued(queuedAt);
        CompletableFuture<GeneratedSpeechHandle.SpeechAudio> future = CompletableFuture
            .supplyAsync(() -> synthesize(request, config), TTS_EXECUTOR)
            .whenComplete((audio, throwable) -> VoiceRuntimeDiagnostics.INSTANCE.recordTtsCompleted(queuedAt));
        return new GeneratedSpeechHandle(resolvePlayerUuid(request), future);
    }

    static boolean shouldSkipForLowLatency(VoiceReplyRequest request, VoiceRuntimeDiagnostics diagnostics) {
        if (request == null || diagnostics == null || !request.lowLatencyPreferred()) {
            return false;
        }
        return diagnostics.lastTtsLatencyMillis() >= LOW_LATENCY_TTS_SKIP_THRESHOLD_MS
            || diagnostics.lastVoiceEndToEndMillis() >= LOW_LATENCY_TOTAL_SKIP_THRESHOLD_MS;
    }

    private GeneratedSpeechHandle.SpeechAudio synthesize(VoiceReplyRequest request, VoiceRuntimeConfig config) {
        VoiceReplyRequest adjustedRequest = applyVoiceModifiers(request);
        EmotionVoiceAdapter.VoiceEmotionParams emotionParams = this.emotionVoiceAdapter.getVoiceParams(adjustedRequest.emotionState());
        String rawPlaybackText = limitForEmotion(adjustedRequest.spokenText(), adjustedRequest.emotionState());

        // Split long text at sentence boundary to avoid TTS audio cutoff
        if (rawPlaybackText.length() > TTS_MAX_TEXT_LENGTH) {
            List<String> segments = splitAtSentenceBoundary(rawPlaybackText, TTS_MAX_TEXT_LENGTH);
            if (segments.size() > 1) {
                ByteArrayOutputStream combined = new ByteArrayOutputStream();
                for (String segment : segments) {
                    GeneratedSpeechHandle.SpeechAudio segAudio = synthesizeSingle(segment, adjustedRequest, emotionParams, config);
                    if (segAudio != null && segAudio.audioBytes() != null) {
                        combined.write(segAudio.audioBytes(), 0, segAudio.audioBytes().length);
                    }
                }
                if (combined.size() == 0) {
                    return null;
                }
                return new GeneratedSpeechHandle.SpeechAudio(
                    resolvePlayerUuid(request),
                    combined.toByteArray(),
                    rawPlaybackText
                );
            }
        }
        String playbackText = rawPlaybackText;

        String cacheKey = buildCacheKey(playbackText, config.ttsModel(), adjustedRequest);
        java.util.Optional<byte[]> cached = this.voiceCache.getCachedVoice(cacheKey);
        if (cached.isPresent()) {
            VoiceRuntimeDiagnostics.INSTANCE.recordCacheHit();
            AiCompanionMod.LOGGER.debug("TTS cache hit for text: {}", playbackText);
            return new GeneratedSpeechHandle.SpeechAudio(
                resolvePlayerUuid(request),
                cached.get(),
                playbackText
            );
        }
        VoiceRuntimeDiagnostics.INSTANCE.recordCacheMiss();

        JsonObject body = new JsonObject();
        body.addProperty("model", config.ttsModel());
        body.addProperty("voice", adjustedRequest.suggestedVoice().isBlank() ? emotionParams.voice() : adjustedRequest.suggestedVoice());
        body.addProperty("input", playbackText);
        body.addProperty("response_format", config.ttsResponseFormat());
        body.addProperty("speed", adjustedRequest.suggestedSpeed());
        if (adjustedRequest.locale() != null && adjustedRequest.locale().startsWith("ko")) {
            VoiceEmotionTone tone = adjustedRequest.emotionTone() == VoiceEmotionTone.CALM
                ? EmotionToneMapper.toVoiceEmotionTone(emotionParams.tone())
                : adjustedRequest.emotionTone();
            String instruction = adjustedRequest.suggestedInstruction();
            body.addProperty(
                "instructions",
                "Speak naturally in Korean as a practical in-world Minecraft companion. "
                    + tone.instructionSuffix()
                    + " "
                    + instruction
            );
        }

        HttpRequest httpRequest = HttpRequest.newBuilder()
            .uri(URI.create(config.baseUrl() + "/audio/speech"))
            .timeout(config.ttsRequestTimeout())
            .header("Authorization", "Bearer " + config.apiKey().orElseThrow())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();

        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                HttpResponse<InputStream> response = this.httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("TTS request failed: status={}, attempt={}", response.statusCode(), attempt + 1);
                    drainQuietly(response.body());
                    if (attempt == 0) {
                        continue;
                    }
                    return null;
                }

                byte[] fullAudio = readStreamingChunks(response.body(), System.currentTimeMillis());

                this.voiceCache.cacheVoice(cacheKey, fullAudio);

                return new GeneratedSpeechHandle.SpeechAudio(
                    resolvePlayerUuid(request),
                    fullAudio,
                    playbackText
                );
            } catch (IOException | InterruptedException | RuntimeException exception) {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                    return null;
                }
                AiCompanionMod.LOGGER.warn("TTS request failed, attempt={}.", attempt + 1, exception);
                if (attempt == 0) {
                    continue;
                }
                return null;
            }
        }
        return null;
    }

    private GeneratedSpeechHandle.SpeechAudio synthesizeSingle(
            String text, VoiceReplyRequest adjustedRequest,
            EmotionVoiceAdapter.VoiceEmotionParams emotionParams, VoiceRuntimeConfig config) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String cacheKey = buildCacheKey(text, config.ttsModel(), adjustedRequest);
        java.util.Optional<byte[]> cached = this.voiceCache.getCachedVoice(cacheKey);
        if (cached.isPresent()) {
            VoiceRuntimeDiagnostics.INSTANCE.recordCacheHit();
            return new GeneratedSpeechHandle.SpeechAudio(null, cached.get(), text);
        }
        VoiceRuntimeDiagnostics.INSTANCE.recordCacheMiss();

        JsonObject body = new JsonObject();
        body.addProperty("model", config.ttsModel());
        body.addProperty("voice", adjustedRequest.suggestedVoice().isBlank() ? emotionParams.voice() : adjustedRequest.suggestedVoice());
        body.addProperty("input", text);
        body.addProperty("response_format", config.ttsResponseFormat());
        body.addProperty("speed", adjustedRequest.suggestedSpeed());
        if (adjustedRequest.locale() != null && adjustedRequest.locale().startsWith("ko")) {
            VoiceEmotionTone tone = adjustedRequest.emotionTone() == VoiceEmotionTone.CALM
                ? EmotionToneMapper.toVoiceEmotionTone(emotionParams.tone())
                : adjustedRequest.emotionTone();
            body.addProperty("instructions",
                "Speak naturally in Korean as a practical in-world Minecraft companion. "
                    + tone.instructionSuffix() + " " + adjustedRequest.suggestedInstruction());
        }

        HttpRequest httpRequest = HttpRequest.newBuilder()
            .uri(URI.create(config.baseUrl() + "/audio/speech"))
            .timeout(config.ttsRequestTimeout())
            .header("Authorization", "Bearer " + config.apiKey().orElseThrow())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();

        try {
            HttpResponse<InputStream> response = this.httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                drainQuietly(response.body());
                return null;
            }
            byte[] audio = readStreamingChunks(response.body(), System.currentTimeMillis());
            this.voiceCache.cacheVoice(cacheKey, audio);
            return new GeneratedSpeechHandle.SpeechAudio(null, audio, text);
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return null;
        }
    }

    static List<String> splitAtSentenceBoundary(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return List.of(text == null ? "" : text);
        }
        List<String> segments = new ArrayList<>();
        String remaining = text;
        while (remaining.length() > maxLength) {
            int splitIndex = -1;
            // Search for sentence-ending punctuation within maxLength
            for (int i = maxLength - 1; i >= 0; i--) {
                char c = remaining.charAt(i);
                if (c == '.' || c == '!' || c == '?' || c == '\u3002' || c == '\uff01' || c == '\uff1f') {
                    splitIndex = i + 1;
                    break;
                }
            }
            if (splitIndex <= 0) {
                // No sentence boundary found; split at last whitespace
                int wsIndex = remaining.lastIndexOf(' ', maxLength - 1);
                splitIndex = wsIndex > 0 ? wsIndex : maxLength;
            }
            segments.add(remaining.substring(0, splitIndex).trim());
            remaining = remaining.substring(splitIndex).trim();
        }
        if (!remaining.isBlank()) {
            segments.add(remaining);
        }
        return segments;
    }

    private byte[] readStreamingChunks(InputStream inputStream, long queuedAt) throws IOException {
        ByteArrayOutputStream collected = new ByteArrayOutputStream();
        byte[] buffer = new byte[STREAM_CHUNK_SIZE];
        int bytesRead;
        boolean firstChunk = true;
        try (inputStream) {
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                byte[] chunk = new byte[bytesRead];
                System.arraycopy(buffer, 0, chunk, 0, bytesRead);
                this.bufferManager.addChunk(chunk);
                collected.write(chunk, 0, bytesRead);
                if (firstChunk) {
                    firstChunk = false;
                    VoiceRuntimeDiagnostics.INSTANCE.recordAudioAcknowledged(queuedAt);
                    VoiceRuntimeDiagnostics.INSTANCE.recordLatency(queuedAt, System.currentTimeMillis());
                }
            }
        }
        return collected.toByteArray();
    }

    private static void drainQuietly(InputStream inputStream) {
        if (inputStream == null) {
            return;
        }
        try (inputStream) {
            inputStream.readAllBytes();
        } catch (IOException ioException) {
            AiCompanionMod.LOGGER.trace("Best-effort stream drain failed", ioException);
        }
    }

    static String buildCacheKey(String text, String model, VoiceReplyRequest request) {
        String voice = request.suggestedVoice();
        double speed = request.suggestedSpeed();
        String emotion = request.emotionState() == null ? "CALM" : request.emotionState().name();
        return model + "|" + voice + "|" + speed + "|" + emotion + "|" + text;
    }

    /**
     * Pre-synthesizes common ACK phrases on first use so they are available
     * from the cache instantly on subsequent requests.
     */
    private void preSynthesizeAckPhrasesIfNeeded(VoiceRuntimeConfig config) {
        if (!this.ackPreSynthesized.compareAndSet(false, true)) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            AiCompanionMod.LOGGER.info("Pre-synthesizing ACK phrases for TTS cache");
            for (String templateKey : ACK_TEMPLATE_KEYS) {
                String fallback = "";
                String phrase = ResponseTemplateLoader.getFirst(templateKey, fallback);
                if (phrase.isBlank()) {
                    continue;
                }
                try {
                    preSynthesizeSinglePhrase(phrase, config);
                } catch (RuntimeException exception) {
                    AiCompanionMod.LOGGER.debug("Failed to pre-synthesize ACK phrase: key={}", templateKey, exception);
                }
            }
            AiCompanionMod.LOGGER.info("ACK phrase pre-synthesis complete, cache size={}", this.voiceCache.size());
        }, TTS_EXECUTOR);
    }

    private void preSynthesizeSinglePhrase(String phrase, VoiceRuntimeConfig config) {
        String cacheKey = buildCacheKey(phrase, config.ttsModel(),
            new VoiceReplyRequest(null, null, phrase, "ko-KR", true));
        if (this.voiceCache.getCachedVoice(cacheKey).isPresent()) {
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("model", config.ttsModel());
        body.addProperty("voice", config.ttsVoice());
        body.addProperty("input", phrase);
        body.addProperty("response_format", config.ttsResponseFormat());
        body.addProperty("speed", config.ttsSpeed());

        HttpRequest httpRequest = HttpRequest.newBuilder()
            .uri(URI.create(config.baseUrl() + "/audio/speech"))
            .timeout(config.ttsRequestTimeout())
            .header("Authorization", "Bearer " + config.apiKey().orElseThrow())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();

        try {
            HttpResponse<InputStream> response = this.httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                byte[] audio;
                try (InputStream is = response.body()) {
                    audio = is.readAllBytes();
                }
                this.voiceCache.cacheVoice(cacheKey, audio);
            } else {
                drainQuietly(response.body());
            }
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            AiCompanionMod.LOGGER.debug("Pre-synthesis HTTP call failed for phrase: {}", phrase, exception);
        }
    }

    VoiceCache voiceCacheForTest() {
        return this.voiceCache;
    }

    TtsBufferManager bufferManagerForTest() {
        return this.bufferManager;
    }

    private String limitForEmotion(String text, dev.aicompanion.mod.ai.emotion.EmotionState state) {
        String normalized = text == null ? "" : text.trim();
        int maxChars = this.emotionVoiceAdapter.getMaxChars(state);
        if (normalized.length() <= maxChars) {
            return normalized;
        }
        return normalized.substring(0, maxChars).trim();
    }

    private static final UUID FALLBACK_UUID = new UUID(0L, 0L);

    private static UUID resolvePlayerUuid(VoiceReplyRequest request) {
        if (request == null || request.player() == null) {
            return FALLBACK_UUID;
        }
        return request.player().getUuid();
    }

    private VoiceReplyRequest applyVoiceModifiers(VoiceReplyRequest request) {
        if (request == null) {
            return null;
        }
        double intensity = request.companion() == null
            ? 0.5D
            : request.companion().getEmotionController().getIntensity();
        VoiceReplyRequest adjusted = this.emotionVoiceModifier.modify(request, request.emotionState(), intensity);
        if (request.companion() != null) {
            adjusted = this.emotionVoiceModifier.adjustForStyle(adjusted, request.companion().getBehaviorSettings().getSocialStyle());
            String text = adjusted.text() == null ? "" : adjusted.text();
            if (text.contains("dialogue:combat:") || text.contains("voice:combat:")) {
                adjusted = this.emotionVoiceModifier.overrideForCombat(adjusted);
            }
            adjusted = this.emotionVoiceModifier.applyVolumeMode(adjusted, adjusted.emotionState());
        }
        return adjusted;
    }

    private static String resolvePlayerName(VoiceReplyRequest request) {
        return request == null || request.player() == null
            ? "unknown"
            : request.player().getName().getString();
    }
}
