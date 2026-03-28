package dev.aicompanion.mod.dialogue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LLM 프로바이더 선택 설정.
 *
 * 환경변수 LLM_PROVIDER=claude 또는 LLM_PROVIDER=openai 로 설정.
 * config/ai-companion.properties 에 llm.provider=claude 로도 가능.
 * 기본값은 openai (API 키가 없으면 NoOp으로 fallback).
 */
public record LlmProviderConfig(Provider provider) {

    private static final Logger LOGGER = LoggerFactory.getLogger(LlmProviderConfig.class);

    public enum Provider {
        OPENAI,
        CLAUDE,
        OLLAMA,
        NONE
    }

    public static LlmProviderConfig load() {
        String raw = resolveRaw();
        Provider provider = parseProvider(raw);
        return new LlmProviderConfig(provider);
    }

    public boolean isClaude() {
        return this.provider == Provider.CLAUDE;
    }

    public boolean isOpenAi() {
        return this.provider == Provider.OPENAI;
    }

    public boolean isOllama() {
        return this.provider == Provider.OLLAMA;
    }

    public boolean isNone() {
        return this.provider == Provider.NONE;
    }

    private static String resolveRaw() {
        String env = System.getenv("LLM_PROVIDER");
        if (env != null && !env.isBlank()) {
            return env.trim();
        }

        String sysProp = System.getProperty("llm.provider");
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }

        // CompanionConfig (ai-companion.json) 에서 읽음
        try {
            String configProvider = dev.aicompanion.mod.config.CompanionConfig.get().getLlmProvider();
            if (configProvider != null && !configProvider.isBlank()) {
                return configProvider.trim();
            }
        } catch (Throwable ignored) {
        }

        // config/ai-companion.properties 에서도 읽음
        try {
            java.nio.file.Path gameDir = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getGameDir().toAbsolutePath().normalize();
            java.nio.file.Path configFile = gameDir.resolve("config").resolve("ai-companion.properties");
            if (java.nio.file.Files.isRegularFile(configFile)) {
                java.util.Properties props = new java.util.Properties();
                try (java.io.BufferedReader reader = java.nio.file.Files.newBufferedReader(configFile)) {
                    props.load(reader);
                }
                String value = props.getProperty("llm.provider", props.getProperty("LLM_PROVIDER", ""));
                if (!value.isBlank()) {
                    return value.trim();
                }
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static Provider parseProvider(String raw) {
        if (raw == null || raw.isBlank()) {
            return Provider.OPENAI;
        }
        String cleaned = raw.strip().toLowerCase(java.util.Locale.ROOT);
        // Remove BOM or invisible chars
        if (!cleaned.isEmpty() && !Character.isLetterOrDigit(cleaned.charAt(0))) {
            cleaned = cleaned.replaceAll("[^a-z0-9_-]", "");
        }
        return switch (cleaned) {
            case "openai", "gpt", "chatgpt", "gpt4", "gpt-4" -> Provider.OPENAI;
            case "claude", "anthropic" -> Provider.CLAUDE;
            case "ollama", "qwen", "local" -> Provider.OLLAMA;
            case "none", "noop", "off" -> Provider.NONE;
            default -> {
                LOGGER.warn("[LlmProviderConfig] Unknown provider '{}' (cleaned='{}'), falling back to OPENAI", raw, cleaned);
                yield Provider.OPENAI;
            }
        };
    }
}
