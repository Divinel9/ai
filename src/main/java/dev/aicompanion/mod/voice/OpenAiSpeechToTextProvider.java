package dev.aicompanion.mod.voice;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

public final class OpenAiSpeechToTextProvider implements SpeechToTextProvider {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    @Override
    public Optional<SpeechInput> transcribe(byte[] audioBytes) {
        if (audioBytes == null || audioBytes.length == 0) {
            return Optional.empty();
        }

        VoiceRuntimeConfig config = VoiceRuntimeConfig.load();
        if (config.apiKey().isEmpty()) {
            AiCompanionMod.LOGGER.debug("Skipping STT because OPENAI_API_KEY is not visible (source={}).", config.apiKeySource());
            return Optional.empty();
        }

        String boundary = "----AiCompanionVoice" + UUID.randomUUID();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(config.baseUrl() + "/audio/transcriptions"))
            .timeout(config.sttRequestTimeout())
            .header("Authorization", "Bearer " + config.apiKey().orElseThrow())
            .header("Content-Type", "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(buildMultipartBody(boundary, config, audioBytes)))
            .build();

        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("STT request failed: status={}, attempt={}", response.statusCode(), attempt + 1);
                    if (attempt == 0) {
                        continue;
                    }
                    return Optional.empty();
                }

                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                String text = json.has("text") && !json.get("text").isJsonNull()
                    ? json.get("text").getAsString().trim()
                    : "";
                if (text.isBlank()) {
                    return Optional.empty();
                }

                String language = json.has("language") && !json.get("language").isJsonNull()
                    ? json.get("language").getAsString()
                    : config.sttLanguage();
                return Optional.of(new SpeechInput(text, normalizeLocale(language), 0.85D));
            } catch (IOException | RuntimeException exception) {
                AiCompanionMod.LOGGER.warn("STT request failed (network), attempt={}.", attempt + 1, exception);
                if (attempt == 0) {
                    continue;
                }
                return Optional.empty();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private byte[] buildMultipartBody(String boundary, VoiceRuntimeConfig config, byte[] audioBytes) {
        StringBuilder builder = new StringBuilder();
        appendTextPart(builder, boundary, "model", config.sttModel());
        appendTextPart(builder, boundary, "language", config.sttLanguage());
        appendTextPart(builder, boundary, "response_format", "json");
        builder.append("--").append(boundary).append("\r\n");
        builder.append("Content-Disposition: form-data; name=\"file\"; filename=\"voice.wav\"\r\n");
        builder.append("Content-Type: audio/wav\r\n\r\n");

        byte[] prefix = builder.toString().getBytes(StandardCharsets.UTF_8);
        byte[] suffix = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] body = new byte[prefix.length + audioBytes.length + suffix.length];
        System.arraycopy(prefix, 0, body, 0, prefix.length);
        System.arraycopy(audioBytes, 0, body, prefix.length, audioBytes.length);
        System.arraycopy(suffix, 0, body, prefix.length + audioBytes.length, suffix.length);
        return body;
    }

    private void appendTextPart(StringBuilder builder, String boundary, String name, String value) {
        builder.append("--").append(boundary).append("\r\n");
        builder.append("Content-Disposition: form-data; name=\"").append(name).append("\"\r\n\r\n");
        builder.append(value).append("\r\n");
    }

    private String normalizeLocale(String language) {
        if (language == null || language.isBlank()) {
            return "ko-KR";
        }
        return switch (language.toLowerCase()) {
            case "ko" -> "ko-KR";
            case "en" -> "en-US";
            default -> language;
        };
    }
}
