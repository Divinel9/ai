package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Server-Sent Events (SSE) streams from OpenAI and Claude APIs.
 * Accumulates content deltas and provides early speech extraction for TTS.
 */
public final class SseStreamParser {

    private static final Pattern SPEECH_PATTERN = Pattern.compile(
        "\"speech\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"?"
    );

    private SseStreamParser() {}

    /**
     * Parse an OpenAI streaming response (chat/completions or responses API).
     * Accumulates content deltas from each SSE event.
     *
     * @param input         the SSE input stream
     * @param speechCallback called with partial speech text as it's detected (may be called multiple times)
     * @return the fully accumulated response content, or empty if parsing failed
     */
    public static Optional<String> parseOpenAiStream(
        InputStream input,
        Consumer<String> speechCallback
    ) {
        StringBuilder accumulated = new StringBuilder();
        String lastExtractedSpeech = "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data: ")) {
                    continue;
                }
                String data = line.substring(6).trim();
                if ("[DONE]".equals(data)) {
                    break;
                }
                try {
                    JsonObject event = JsonParser.parseString(data).getAsJsonObject();
                    String delta = extractOpenAiDelta(event);
                    if (!delta.isEmpty()) {
                        accumulated.append(delta);
                        // Try to extract speech field early for TTS
                        String currentSpeech = extractPartialSpeech(accumulated.toString());
                        if (!currentSpeech.isEmpty() && !currentSpeech.equals(lastExtractedSpeech)) {
                            lastExtractedSpeech = currentSpeech;
                            if (speechCallback != null) {
                                speechCallback.accept(currentSpeech);
                            }
                        }
                    }
                } catch (RuntimeException e) {
                    AiCompanionMod.LOGGER.debug("Skipping malformed SSE event: {}", data);
                }
            }
        } catch (IOException e) {
            if (isStreamCancelled(e)) {
                AiCompanionMod.LOGGER.debug("OpenAI SSE stream cancelled mid-read, returning partial content");
            } else {
                AiCompanionMod.LOGGER.warn("Error reading OpenAI SSE stream", e);
            }
            if (accumulated.isEmpty()) {
                return Optional.empty();
            }
        }
        return accumulated.isEmpty() ? Optional.empty() : Optional.of(accumulated.toString());
    }

    /**
     * Parse a Claude (Anthropic) streaming response.
     * Accumulates text deltas from content_block_delta events.
     *
     * @param input         the SSE input stream
     * @param speechCallback called with partial speech text as it's detected
     * @return the fully accumulated response content, or empty if parsing failed
     */
    public static Optional<String> parseClaudeStream(
        InputStream input,
        Consumer<String> speechCallback
    ) {
        StringBuilder accumulated = new StringBuilder();
        String lastExtractedSpeech = "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("event: ") && !line.startsWith("data: ")) {
                    continue;
                }
                if (line.startsWith("event: ")) {
                    // Read the data line that follows
                    String eventType = line.substring(7).trim();
                    String dataLine = reader.readLine();
                    if (dataLine == null || !dataLine.startsWith("data: ")) {
                        continue;
                    }
                    String data = dataLine.substring(6).trim();

                    if ("content_block_delta".equals(eventType)) {
                        try {
                            JsonObject event = JsonParser.parseString(data).getAsJsonObject();
                            String delta = extractClaudeDelta(event);
                            if (!delta.isEmpty()) {
                                accumulated.append(delta);
                                String currentSpeech = extractPartialSpeech(accumulated.toString());
                                if (!currentSpeech.isEmpty() && !currentSpeech.equals(lastExtractedSpeech)) {
                                    lastExtractedSpeech = currentSpeech;
                                    if (speechCallback != null) {
                                        speechCallback.accept(currentSpeech);
                                    }
                                }
                            }
                        } catch (RuntimeException e) {
                            AiCompanionMod.LOGGER.debug("Skipping malformed Claude SSE event: {}", data);
                        }
                    } else if ("message_stop".equals(eventType)) {
                        break;
                    }
                }
            }
        } catch (IOException e) {
            if (isStreamCancelled(e)) {
                AiCompanionMod.LOGGER.debug("Claude SSE stream cancelled mid-read, returning partial content");
            } else {
                AiCompanionMod.LOGGER.warn("Error reading Claude SSE stream", e);
            }
            if (accumulated.isEmpty()) {
                return Optional.empty();
            }
        }
        return accumulated.isEmpty() ? Optional.empty() : Optional.of(accumulated.toString());
    }

    /**
     * Extract the content delta from an OpenAI streaming event.
     * Supports both chat/completions format (choices[0].delta.content)
     * and responses API format (output items).
     */
    private static String extractOpenAiDelta(JsonObject event) {
        // chat/completions format: choices[0].delta.content
        if (event.has("choices")) {
            var choices = event.getAsJsonArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JsonObject choice = choices.get(0).getAsJsonObject();
                if (choice.has("delta")) {
                    JsonObject delta = choice.getAsJsonObject("delta");
                    if (delta.has("content") && !delta.get("content").isJsonNull()) {
                        return delta.get("content").getAsString();
                    }
                }
            }
        }
        // responses API streaming format: type=response.output_text.delta
        if (event.has("type")) {
            String type = event.get("type").getAsString();
            if ("response.output_text.delta".equals(type) && event.has("delta")) {
                JsonElement delta = event.get("delta");
                if (delta != null && !delta.isJsonNull() && delta.isJsonPrimitive()) {
                    return delta.getAsString();
                }
            }
        }
        return "";
    }

    /**
     * Extract the text delta from a Claude content_block_delta event.
     * Expected format: {"type":"content_block_delta","delta":{"type":"text_delta","text":"..."}}
     */
    private static String extractClaudeDelta(JsonObject event) {
        if (!event.has("delta")) {
            return "";
        }
        JsonObject delta = event.getAsJsonObject("delta");
        if (delta == null) {
            return "";
        }
        if ("text_delta".equals(getStringField(delta, "type")) && delta.has("text")) {
            JsonElement text = delta.get("text");
            if (text != null && !text.isJsonNull()) {
                return text.getAsString();
            }
        }
        return "";
    }

    /**
     * Extract the speech field value from a potentially incomplete JSON string.
     * Uses regex since the JSON may not be complete enough to parse.
     */
    static String extractPartialSpeech(String partialJson) {
        if (partialJson == null || partialJson.isEmpty()) {
            return "";
        }
        Matcher matcher = SPEECH_PATTERN.matcher(partialJson);
        if (matcher.find()) {
            String speech = matcher.group(1);
            // Unescape basic JSON escapes
            speech = speech
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\\\", "\\");
            // Unescape Unicode sequences (backslash-u followed by 4 hex digits)
            if (speech.contains("\\u")) {
                StringBuilder sb = new StringBuilder();
                int i = 0;
                while (i < speech.length()) {
                    if (i + 5 < speech.length() && speech.charAt(i) == '\\' && speech.charAt(i+1) == 'u') {
                        try {
                            int code = Integer.parseInt(speech.substring(i+2, i+6), 16);
                            sb.append((char) code);
                            i += 6;
                        } catch (NumberFormatException e) {
                            sb.append(speech.charAt(i));
                            i++;
                        }
                    } else {
                        sb.append(speech.charAt(i));
                        i++;
                    }
                }
                speech = sb.toString();
            }
            return speech;
        }
        return "";
    }

    /**
     * Check if an IOException was caused by stream cancellation (e.g. cancelPending()).
     * These are expected during normal operation and should not be logged as errors.
     */
    private static boolean isStreamCancelled(IOException e) {
        String msg = e.getMessage();
        if (msg == null) return false;
        String lower = msg.toLowerCase();
        return lower.contains("closed") || lower.contains("cancelled")
            || lower.contains("canceled") || lower.contains("stream cancelled")
            || lower.contains("socket closed") || lower.contains("stream closed");
    }

    private static String getStringField(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }
}
