package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.config.CompanionConfig;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public record VoiceRuntimeConfig(
    Optional<String> apiKey,
    String apiKeySource,
    String baseUrl,
    String sttModel,
    String sttLanguage,
    double sttMinConfidence,
    String ttsModel,
    String ttsVoice,
    String ttsResponseFormat,
    double ttsSpeed,
    double audioMinRmsDb,
    int sttMaxRetries,
    long sttRetryDelayMs,
    int maxQueuedReplies,
    long maxSessionDurationMs,
    Duration sttRequestTimeout,
    Duration ttsRequestTimeout,
    long micSensitivityGateMs,
    double micSensitivityDb
) {
    private static final double DEFAULT_STT_MIN_CONFIDENCE = 0.60D;
    static final boolean DEFAULT_VOICE_ENABLED = true;
    static final String DEFAULT_STT_LANGUAGE = "ko";
    static final String DEFAULT_TTS_LANGUAGE = "ko";
    static final String SUPPORTED_LANGUAGES = "ko,en,ja";
    private static volatile boolean voiceEnabled = DEFAULT_VOICE_ENABLED;
    private static volatile String runtimeTtsLanguage = DEFAULT_TTS_LANGUAGE;

    public VoiceRuntimeConfig(
        Optional<String> apiKey,
        String apiKeySource,
        String baseUrl,
        String sttModel,
        String sttLanguage,
        String ttsModel,
        String ttsVoice,
        String ttsResponseFormat,
        double ttsSpeed,
        Duration sttRequestTimeout,
        Duration ttsRequestTimeout
    ) {
        this(apiKey, apiKeySource, baseUrl, sttModel, sttLanguage, 0.0D, ttsModel, ttsVoice, ttsResponseFormat, ttsSpeed, -40.0D, 2, 0L, 5, 30_000L, sttRequestTimeout, ttsRequestTimeout, 8_000L, 6.0D);
    }

    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    private static final String DEFAULT_STT_MODEL = "gpt-4o-transcribe";
    private static final String DEFAULT_TTS_MODEL = "gpt-4o-mini-tts";
    private static final String DEFAULT_TTS_VOICE = "alloy";
    private static final String DEFAULT_TTS_RESPONSE_FORMAT = "pcm";
    private static final double DEFAULT_TTS_SPEED = 1.2D;
    private static final long DEFAULT_STT_TIMEOUT_MS = 12_000L;
    private static final long DEFAULT_TTS_TIMEOUT_MS = 30_000L;

    public static VoiceRuntimeConfig load() {
        CompanionConfig config = CompanionConfig.get();
        Value apiKey = resolve(List.of("OPENAI_API_KEY"), List.of("openai.api.key"))
            .or(() -> {
                String cfgKey = config.getOpenaiApiKey();
                if (cfgKey != null && !cfgKey.isBlank()) {
                    return Optional.of(new Value(cfgKey.trim(), "config:ai-companion.json"));
                }
                return Optional.empty();
            })
            .orElse(new Value("", "none"));
        Value baseUrl = resolve(List.of("OPENAI_BASE_URL"), List.of("openai.base_url"))
            .orElse(new Value(blankToDefault(config.getOpenaiBaseUrl(), DEFAULT_BASE_URL), "config:ai-companion.json"));
        Value sttModel = resolve(List.of("OPENAI_STT_MODEL"), List.of("openai.stt.model"))
            .orElse(new Value(DEFAULT_STT_MODEL, "default"));
        Value sttLanguage = resolve(List.of("OPENAI_STT_LANGUAGE"), List.of("openai.stt.language"))
            .orElse(new Value(blankToDefault(config.getVoiceLanguage(), DEFAULT_STT_LANGUAGE), "config:ai-companion.json"));
        Value ttsModel = resolve(List.of("OPENAI_TTS_MODEL"), List.of("openai.tts.model"))
            .orElse(new Value(blankToDefault(config.getTtsModel(), DEFAULT_TTS_MODEL), "config:ai-companion.json"));
        Value ttsVoice = resolve(List.of("OPENAI_TTS_VOICE"), List.of("openai.tts.voice"))
            .orElse(new Value(blankToDefault(config.getTtsVoice(), DEFAULT_TTS_VOICE), "config:ai-companion.json"));
        Value ttsResponseFormat = resolve(List.of("OPENAI_TTS_RESPONSE_FORMAT"), List.of("openai.tts.response_format"))
            .orElse(new Value(DEFAULT_TTS_RESPONSE_FORMAT, "default"));
        Value ttsSpeed = resolve(List.of("OPENAI_TTS_SPEED"), List.of("openai.tts.speed"))
            .orElse(new Value(Double.toString(config.getTtsSpeed()), "config:ai-companion.json"));
        Value sttTimeout = resolve(List.of("OPENAI_STT_TIMEOUT_MS"), List.of("openai.stt.timeout_ms"))
            .orElse(new Value(Long.toString(DEFAULT_STT_TIMEOUT_MS), "default"));
        Value ttsTimeout = resolve(List.of("OPENAI_TTS_TIMEOUT_MS"), List.of("openai.tts.timeout_ms"))
            .orElse(new Value(Long.toString(DEFAULT_TTS_TIMEOUT_MS), "default"));

        Value sttMinConfidence = resolve(List.of("AI_COMPANION_STT_MIN_CONFIDENCE"), List.of("ai.companion.stt.min_confidence"))
            .orElse(new Value(Double.toString(DEFAULT_STT_MIN_CONFIDENCE), "default"));

        setVoiceEnabled(config.isVoiceEnabled());
        setTtsLanguage(config.getVoiceLanguage());

        return new VoiceRuntimeConfig(
            apiKey.value().isBlank() ? Optional.empty() : Optional.of(apiKey.value()),
            apiKey.source(),
            blankToDefault(baseUrl.value(), DEFAULT_BASE_URL),
            blankToDefault(sttModel.value(), DEFAULT_STT_MODEL),
            blankToDefault(sttLanguage.value(), DEFAULT_STT_LANGUAGE),
            parseDoubleOrDefault(sttMinConfidence.value(), DEFAULT_STT_MIN_CONFIDENCE),
            blankToDefault(ttsModel.value(), DEFAULT_TTS_MODEL),
            blankToDefault(ttsVoice.value(), DEFAULT_TTS_VOICE),
            blankToDefault(ttsResponseFormat.value(), DEFAULT_TTS_RESPONSE_FORMAT),
            parseDoubleOrDefault(ttsSpeed.value(), DEFAULT_TTS_SPEED),
            -40.0D,
            3,
            500L,
            5,
            300_000L,
            Duration.ofMillis(parseLongOrDefault(sttTimeout.value(), DEFAULT_STT_TIMEOUT_MS)),
            Duration.ofMillis(parseLongOrDefault(ttsTimeout.value(), DEFAULT_TTS_TIMEOUT_MS)),
            200L,
            -40.0D
        );
    }

    private static Optional<Value> resolve(List<String> envKeys, List<String> propertyKeys) {
        for (String envKey : envKeys) {
            String envValue = System.getenv(envKey);
            if (envValue != null && !envValue.isBlank()) {
                return Optional.of(new Value(envValue.trim(), "env:" + envKey));
            }
        }

        for (String propertyKey : propertyKeys) {
            String systemProperty = System.getProperty(propertyKey);
            if (systemProperty != null && !systemProperty.isBlank()) {
                return Optional.of(new Value(systemProperty.trim(), "system:" + propertyKey));
            }
        }

        for (Path path : candidateFiles()) {
            Optional<Value> fromFile = readFromFile(path, envKeys, propertyKeys);
            if (fromFile.isPresent()) {
                return fromFile;
            }
        }
        return Optional.empty();
    }

    private static List<Path> candidateFiles() {
        List<Path> files = new ArrayList<>();
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        Path gameDir = resolveGameDir();
        files.add(cwd.resolve(".env"));
        files.add(cwd.resolve("openai.env"));
        files.add(cwd.resolve("config").resolve("ai-companion.properties"));
        if (!gameDir.equals(cwd)) {
            files.add(gameDir.resolve(".env"));
            files.add(gameDir.resolve("openai.env"));
            files.add(gameDir.resolve("config").resolve("ai-companion.properties"));
        }
        return files;
    }

    private static Path resolveGameDir() {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
        } catch (Throwable ignored) {
            return Paths.get("").toAbsolutePath().normalize();
        }
    }

    private static Optional<Value> readFromFile(Path path, List<String> envKeys, List<String> propertyKeys) {
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }

        try {
            String content = Files.readString(path);
            for (String envKey : envKeys) {
                Optional<String> dotenvValue = parseDotEnv(content, envKey);
                if (dotenvValue.isPresent()) {
                    return Optional.of(new Value(dotenvValue.get(), "file:" + path.getFileName()));
                }
            }

            Properties properties = new Properties();
            properties.load(new StringReader(content));
            for (String propertyKey : propertyKeys) {
                String propertyValue = properties.getProperty(propertyKey);
                if (propertyValue != null && !propertyValue.isBlank()) {
                    return Optional.of(new Value(propertyValue.trim(), "file:" + path.getFileName()));
                }
            }
        } catch (IOException ignored) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private static Optional<String> parseDotEnv(String content, String key) {
        for (String rawLine : content.split("\\R")) {
            String line = rawLine.trim();
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            int index = line.indexOf('=');
            if (index <= 0) {
                continue;
            }
            if (!line.substring(0, index).trim().equals(key)) {
                continue;
            }

            String value = line.substring(index + 1).trim();
            if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                value = value.substring(1, value.length() - 1);
            }
            return value.isBlank() ? Optional.empty() : Optional.of(value);
        }
        return Optional.empty();
    }

    private static String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static double parseDoubleOrDefault(String value, double fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static long parseLongOrDefault(String value, long fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private record Value(String value, String source) {
    }

    public VoiceRuntimeConfig withSttMinConfidence(double newValue) {
        return new VoiceRuntimeConfig(
            this.apiKey,
            this.apiKeySource,
            this.baseUrl,
            this.sttModel,
            this.sttLanguage,
            newValue,
            this.ttsModel,
            this.ttsVoice,
            this.ttsResponseFormat,
            this.ttsSpeed,
            this.audioMinRmsDb,
            this.sttMaxRetries,
            this.sttRetryDelayMs,
            this.maxQueuedReplies,
            this.maxSessionDurationMs,
            this.sttRequestTimeout,
            this.ttsRequestTimeout,
            this.micSensitivityGateMs,
            this.micSensitivityDb
        );
    }

    public static void setVoiceEnabled(boolean enabled) {
        voiceEnabled = enabled;
    }

    public static boolean isVoiceEnabled() {
        return voiceEnabled;
    }

    public static void setTtsLanguage(String language) {
        if (language == null || language.isBlank()) {
            runtimeTtsLanguage = DEFAULT_TTS_LANGUAGE;
            return;
        }
        String normalized = language.trim().toLowerCase();
        for (String supported : SUPPORTED_LANGUAGES.split(",")) {
            if (supported.equals(normalized)) {
                runtimeTtsLanguage = normalized;
                return;
            }
        }
        runtimeTtsLanguage = DEFAULT_TTS_LANGUAGE;
    }

    public static String getTtsLanguage() {
        return runtimeTtsLanguage;
    }
}
