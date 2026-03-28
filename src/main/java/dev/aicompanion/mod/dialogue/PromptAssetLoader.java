package dev.aicompanion.mod.dialogue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Loads prompt text assets with the following priority:
 * <ol>
 *   <li>Classpath (JAR resources under {@code /assets/ai-companion/})</li>
 *   <li>Filesystem (relative to working directory)</li>
 *   <li>Fallback string</li>
 * </ol>
 */
public final class PromptAssetLoader {
    private static final String CLASSPATH_PREFIX = "/assets/ai-companion/";

    private PromptAssetLoader() {
    }

    public static String loadText(String relativePath, String fallback) {
        // 1. Try classpath (inside JAR)
        String classpathResult = loadFromClasspath(relativePath);
        if (classpathResult != null) {
            return classpathResult;
        }

        // 2. Try filesystem
        Path path = Paths.get(relativePath).toAbsolutePath().normalize();
        if (Files.isRegularFile(path)) {
            try {
                return Files.readString(path);
            } catch (IOException ignored) {
                // fall through
            }
        }

        // 3. Try filesystem under game directory
        try {
            Path gameDir = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getGameDir().toAbsolutePath().normalize();
            Path gamePath = gameDir.resolve(relativePath);
            if (Files.isRegularFile(gamePath)) {
                return Files.readString(gamePath);
            }
        } catch (Throwable ignored) {
            // FabricLoader not available or file not found
        }

        return fallback;
    }

    public static boolean exists(String relativePath) {
        // Check classpath first
        if (PromptAssetLoader.class.getResourceAsStream(CLASSPATH_PREFIX + relativePath) != null) {
            return true;
        }
        return Files.isRegularFile(Paths.get(relativePath).toAbsolutePath().normalize());
    }

    private static String loadFromClasspath(String relativePath) {
        String resourcePath = CLASSPATH_PREFIX + relativePath;
        try (InputStream is = PromptAssetLoader.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
            // fall through
        }
        return null;
    }
}
