package dev.aicompanion.mod.dialogue;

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

public record OpenAiRuntimeConfig(
    Optional<String> apiKey,
    String apiKeySource,
    Optional<String> model,
    Optional<String> baseUrl,
    Duration requestTimeout
) {
    private static final long DEFAULT_REQUEST_TIMEOUT_MS = 8_000L;

    public static OpenAiRuntimeConfig load() {
        CompanionConfig config = CompanionConfig.get();
        Value apiKey = resolve("OPENAI_API_KEY", "openai.api.key")
            .or(() -> {
                String cfgKey = config.getOpenaiApiKey();
                if (cfgKey != null && !cfgKey.isBlank()) {
                    return Optional.of(new Value(cfgKey.trim(), "config:ai-companion.json"));
                }
                return Optional.empty();
            })
            .orElse(new Value("", "none"));
        Value model = resolve("OPENAI_MODEL", "openai.model")
            .orElse(new Value(config.getOpenaiModel(), "config:ai-companion.json"));
        // Base URL resolution priority: OPENAI_BASE_URL > LLM_BASE_URL > config
        Value baseUrl = resolveLlmBaseUrl(config);
        Value requestTimeout = resolve("OPENAI_REQUEST_TIMEOUT_MS", "openai.request_timeout_ms")
            .orElse(new Value(Long.toString(DEFAULT_REQUEST_TIMEOUT_MS), "default"));
        String resolvedBaseUrl = baseUrl.value().isBlank() ? "" : baseUrl.value();
        // OPENAI_API_KEY is required — no automatic fallback to local LLM
        Optional<String> effectiveApiKey = apiKey.value().isBlank()
            ? Optional.empty()
            : Optional.of(apiKey.value());
        dev.aicompanion.mod.AiCompanionMod.LOGGER.info("OpenAiRuntimeConfig loaded: resolvedBaseUrl='{}', source='{}'", resolvedBaseUrl, baseUrl.source());
        return new OpenAiRuntimeConfig(
            effectiveApiKey,
            apiKey.source(),
            model.value().isBlank() ? Optional.empty() : Optional.of(model.value()),
            resolvedBaseUrl.isBlank() ? Optional.empty() : Optional.of(resolvedBaseUrl),
            Duration.ofMillis(parseLongOrDefault(requestTimeout.value(), DEFAULT_REQUEST_TIMEOUT_MS))
        );
    }

    private static Value resolveLlmBaseUrl(CompanionConfig config) {
        // Priority: env OPENAI_BASE_URL > system property > config file
        Optional<Value> envOrProp = resolve("OPENAI_BASE_URL", "openai.base_url");
        if (envOrProp.isPresent()) {
            return envOrProp.get();
        }
        // Fallback to saved config
        String configUrl = config.getOpenaiBaseUrl();
        if (configUrl != null && !configUrl.isBlank()) {
            return new Value(configUrl, "config:ai-companion.json");
        }
        return new Value("", "default");
    }

    private static boolean isLocalUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        String lower = url.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("localhost") || lower.contains("127.0.0.1");
    }

    private static Optional<Value> resolve(String envKey, String propertyKey) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            return Optional.of(new Value(envValue.trim(), "env:" + envKey));
        }

        String systemProperty = System.getProperty(propertyKey);
        if (systemProperty != null && !systemProperty.isBlank()) {
            return Optional.of(new Value(systemProperty.trim(), "system:" + propertyKey));
        }

        for (Path path : candidateFiles()) {
            Optional<Value> fromFile = readFromFile(path, envKey, propertyKey);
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

    private static Optional<Value> readFromFile(Path path, String envKey, String propertyKey) {
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try {
            String content = Files.readString(path);
            Optional<String> dotenvValue = parseDotEnv(content, envKey);
            if (dotenvValue.isPresent()) {
                return Optional.of(new Value(dotenvValue.get(), "file:" + path.getFileName()));
            }

            Properties properties = new Properties();
            properties.load(new StringReader(content));
            String propertyValue = firstNonBlank(
                properties.getProperty(envKey),
                properties.getProperty(propertyKey),
                properties.getProperty(propertyKey.replace('_', '.'))
            );
            if (propertyValue != null) {
                return Optional.of(new Value(propertyValue.trim(), "file:" + path.getFileName()));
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
            String candidateKey = line.substring(0, index).trim();
            if (!candidateKey.equals(key)) {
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

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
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
}
