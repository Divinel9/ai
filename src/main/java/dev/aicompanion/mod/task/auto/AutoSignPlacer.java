package dev.aicompanion.mod.task.auto;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class AutoSignPlacer {
    public static final int SIGN_MAX_TEXT_LENGTH = 15;
    private static final boolean NAME_CHECK_ON_SPAWN = true;
    private static final int SUFFIX_FORMAT_START = 1;
    private static final int MAX_DUPLICATE_NAMES = 10;

    public Optional<SignPlacement> planSign(String message, BlockPos location) {
        if (location == null || message == null || message.isBlank()) {
            return Optional.empty();
        }
        String normalized = normalizeMessage(message);
        return normalized.isBlank() ? Optional.empty() : Optional.of(new SignPlacement(location, normalized));
    }

    public String ensureUniqueName(String baseName, java.util.List<String> existingNames) {
        String normalized = normalizeMessage(baseName == null ? "" : baseName);
        if (!NAME_CHECK_ON_SPAWN || normalized.isBlank()) {
            return normalized;
        }
        java.util.List<String> safeExisting = existingNames == null ? java.util.List.of() : existingNames.stream()
            .filter(name -> name != null && !name.isBlank())
            .map(AutoSignPlacer::normalizeMessage)
            .toList();
        if (!safeExisting.contains(normalized)) {
            return normalized;
        }
        for (int index = SUFFIX_FORMAT_START; index <= MAX_DUPLICATE_NAMES; index++) {
            String candidate = normalizeMessage(normalized + "#" + index);
            if (!safeExisting.contains(candidate)) {
                return candidate;
            }
        }
        return normalizeMessage(normalized + "#" + MAX_DUPLICATE_NAMES);
    }

    private static String normalizeMessage(String message) {
        String trimmed = message.trim().toLowerCase(Locale.ROOT);
        return trimmed.length() <= SIGN_MAX_TEXT_LENGTH ? trimmed : trimmed.substring(0, SIGN_MAX_TEXT_LENGTH);
    }

    public record SignPlacement(BlockPos location, String message) {
        public SignPlacement {
            location = location == null ? BlockPos.ORIGIN : location.toImmutable();
            message = message == null ? "" : message;
        }
    }
}
