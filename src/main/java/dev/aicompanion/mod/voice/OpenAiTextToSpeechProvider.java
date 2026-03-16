package dev.aicompanion.mod.voice;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class OpenAiTextToSpeechProvider implements TextToSpeechProvider {
    private static final long LOW_LATENCY_TTS_SKIP_THRESHOLD_MS = 2_500L;
    private static final long LOW_LATENCY_TOTAL_SKIP_THRESHOLD_MS = 4_000L;
    private static final ExecutorService TTS_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-tts");
        thread.setDaemon(true);
        return thread;
    });

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    @Override
    public StreamingSpeechHandle synthesizeStreaming(VoiceReplyRequest request) {
        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();
        if (config.apiKey().isEmpty() || request.text() == null || request.text().isBlank()) {
            return new GeneratedSpeechHandle(request.player().getUuid(), CompletableFuture.completedFuture(null));
        }
        if (shouldSkipForLowLatency(request, VoiceRuntimeDiagnostics.INSTANCE)) {
            AiCompanionMod.LOGGER.info(
                "Skipping low-latency TTS reply due to recent voice latency: player={}, ttsMs={}, totalMs={}",
                request.player().getName().getString(),
                VoiceRuntimeDiagnostics.INSTANCE.lastTtsLatencyMillis(),
                VoiceRuntimeDiagnostics.INSTANCE.lastVoiceEndToEndMillis()
            );
            return new GeneratedSpeechHandle(request.player().getUuid(), CompletableFuture.completedFuture(null));
        }

        long queuedAt = System.currentTimeMillis();
        VoiceRuntimeDiagnostics.INSTANCE.recordTtsQueued(queuedAt);
        CompletableFuture<GeneratedSpeechHandle.SpeechAudio> future = CompletableFuture
            .supplyAsync(() -> synthesize(request, config), TTS_EXECUTOR)
            .whenComplete((audio, throwable) -> VoiceRuntimeDiagnostics.INSTANCE.recordTtsCompleted(queuedAt));
        return new GeneratedSpeechHandle(request.player().getUuid(), future);
    }

    static boolean shouldSkipForLowLatency(VoiceReplyRequest request, VoiceRuntimeDiagnostics diagnostics) {
        if (request == null || diagnostics == null || !request.lowLatencyPreferred()) {
            return false;
        }
        return diagnostics.lastTtsLatencyMillis() >= LOW_LATENCY_TTS_SKIP_THRESHOLD_MS
            || diagnostics.lastVoiceEndToEndMillis() >= LOW_LATENCY_TOTAL_SKIP_THRESHOLD_MS;
    }

    private GeneratedSpeechHandle.SpeechAudio synthesize(VoiceReplyRequest request, VoiceRuntimeConfig config) {
        JsonObject body = new JsonObject();
        body.addProperty("model", config.ttsModel());
        body.addProperty("voice", config.ttsVoice());
        body.addProperty("input", request.text());
        body.addProperty("response_format", config.ttsResponseFormat());
        body.addProperty("speed", config.ttsSpeed());
        if (request.locale() != null && request.locale().startsWith("ko")) {
            body.addProperty("instructions", "Speak naturally in Korean as a practical in-world Minecraft companion.");
        }

        HttpRequest httpRequest = HttpRequest.newBuilder()
            .uri(URI.create(config.baseUrl() + "/audio/speech"))
            .timeout(config.ttsRequestTimeout())
            .header("Authorization", "Bearer " + config.apiKey().orElseThrow())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();

        try {
            HttpResponse<byte[]> response = this.httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                AiCompanionMod.LOGGER.warn("TTS request failed: status={}", response.statusCode());
                return null;
            }

            return new GeneratedSpeechHandle.SpeechAudio(
                request.player().getUuid(),
                response.body(),
                request.text()
            );
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            AiCompanionMod.LOGGER.warn("TTS request failed.", exception);
            return null;
        }
    }
}