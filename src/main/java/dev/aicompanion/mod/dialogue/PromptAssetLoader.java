package dev.aicompanion.mod.dialogue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class PromptAssetLoader {
    private PromptAssetLoader() {
    }

    public static String loadText(String relativePath, String fallback) {
        Path path = Paths.get(relativePath).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            return fallback;
        }
        try {
            return Files.readString(path);
        } catch (IOException ignored) {
            return fallback;
        }
    }

    public static boolean exists(String relativePath) {
        return Files.isRegularFile(Paths.get(relativePath).toAbsolutePath().normalize());
    }
}
