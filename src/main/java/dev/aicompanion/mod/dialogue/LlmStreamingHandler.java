package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * SSE streaming response handler for OpenAI/Claude APIs.
 * Emits partial responses buffered to sentence boundaries for smoother UX.
 * Times out after 10 seconds of inactivity.
 */
public final class LlmStreamingHandler {
    private static final long INACTIVITY_TIMEOUT_MS = 10_000L;
    private static final String SENTENCE_BOUNDARY_REGEX = "[.!?\\n]";

    private LlmStreamingHandler() {}

    /**
     * Parse an SSE stream, emitting partial text at sentence boundaries.
     *
     * @param input              the SSE input stream
     * @param partialCallback    called with each buffered sentence fragment
     * @param provider           "openai" or "claude" to select the correct delta extractor
     * @return the fully accumulated response, or empty on failure
     */
    public static Optional<String> handleStream(
        InputStream input,
        Consumer<String> partialCallback,
        String provider
    ) {
        if (input == null) {
            return Optional.empty();
        }
        boolean isOpenAi = !"claude".equalsIgnoreCase(provider);

        StringBuilder accumulated = new StringBuilder();
        StringBuilder sentenceBuffer = new StringBuilder();
        long lastDataTime = System.currentTimeMillis();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // Check inactivity timeout
                if (System.currentTimeMillis() - lastDataTime > INACTIVITY_TIMEOUT_MS) {
                    AiCompanionMod.LOGGER.warn("LlmStreamingHandler: inactivity timeout after {}ms", INACTIVITY_TIMEOUT_MS);
                    break;
                }

                String delta = extractDelta(line, isOpenAi);
                if (delta == null) {
                    // Check for stream termination
                    if (line.contains("[DONE]") || line.contains("message_stop")) {
                        break;
                    }
                    continue;
                }
                if (delta.isEmpty()) {
                    continue;
                }

                lastDataTime = System.currentTimeMillis();
                accumulated.append(delta);
                sentenceBuffer.append(delta);

                // Emit at sentence boundaries
                String buffered = sentenceBuffer.toString();
                int lastBoundary = findLastSentenceBoundary(buffered);
                if (lastBoundary >= 0 && partialCallback != null) {
                    String fragment = buffered.substring(0, lastBoundary + 1).trim();
                    if (!fragment.isEmpty()) {
                        partialCallback.accept(fragment);
                    }
                    sentenceBuffer.delete(0, lastBoundary + 1);
                }
            }
        } catch (IOException e) {
            AiCompanionMod.LOGGER.warn("Error reading LLM SSE stream", e);
        }

        // Flush remaining buffer
        if (sentenceBuffer.length() > 0 && partialCallback != null) {
            String remaining = sentenceBuffer.toString().trim();
            if (!remaining.isEmpty()) {
                partialCallback.accept(remaining);
            }
        }

        return accumulated.isEmpty() ? Optional.empty() : Optional.of(accumulated.toString());
    }

    /**
     * Extract a content delta from an SSE line.
     * Returns null if the line is not a data line, empty string if no content found.
     */
    private static String extractDelta(String line, boolean isOpenAi) {
        if (!line.startsWith("data: ")) {
            return null;
        }
        String data = line.substring(6).trim();
        if ("[DONE]".equals(data)) {
            return null;
        }
        try {
            com.google.gson.JsonObject event = com.google.gson.JsonParser.parseString(data).getAsJsonObject();
            if (isOpenAi) {
                return extractOpenAiDelta(event);
            } else {
                return extractClaudeDelta(event);
            }
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static String extractOpenAiDelta(com.google.gson.JsonObject event) {
        if (event.has("choices")) {
            var choices = event.getAsJsonArray("choices");
            if (choices != null && !choices.isEmpty()) {
                var choice = choices.get(0).getAsJsonObject();
                if (choice.has("delta")) {
                    var delta = choice.getAsJsonObject("delta");
                    if (delta.has("content") && !delta.get("content").isJsonNull()) {
                        return delta.get("content").getAsString();
                    }
                }
            }
        }
        if (event.has("type") && "response.output_text.delta".equals(event.get("type").getAsString())) {
            if (event.has("delta") && event.get("delta").isJsonPrimitive()) {
                return event.get("delta").getAsString();
            }
        }
        return "";
    }

    private static String extractClaudeDelta(com.google.gson.JsonObject event) {
        if (!event.has("delta")) {
            return "";
        }
        var delta = event.getAsJsonObject("delta");
        if (delta != null && delta.has("text") && !delta.get("text").isJsonNull()) {
            return delta.get("text").getAsString();
        }
        return "";
    }

    private static int findLastSentenceBoundary(String text) {
        int last = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == '\n') {
                last = i;
            }
        }
        return last;
    }
}
