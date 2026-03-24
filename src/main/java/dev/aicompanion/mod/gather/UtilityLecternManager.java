package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityLecternManager {
    static final int LECTERN_SIGNAL_MAX = 15;

    String placeBook(BlockPos lecternPos, String bookContent) {
        BlockPos pos = lecternPos == null ? BlockPos.ORIGIN : lecternPos;
        return "utility:lectern:place=" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ":book=" + sanitize(bookContent);
    }

    String retrieveBook(BlockPos lecternPos) {
        BlockPos pos = lecternPos == null ? BlockPos.ORIGIN : lecternPos;
        return "utility:lectern:retrieve=" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ":signal=" + LECTERN_SIGNAL_MAX;
    }

    int getSignalStrength(int page, int totalPages) {
        if (totalPages <= 0) {
            return 0;
        }
        double ratio = (double) Math.max(0, page) / (double) totalPages;
        return (int) Math.min(LECTERN_SIGNAL_MAX, Math.round(ratio * LECTERN_SIGNAL_MAX));
    }

    String emitCode(String action, int signal) {
        return "utility:lectern:action=" + sanitize(action) + ":signal=" + Math.max(0, signal);
    }

    private String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "empty";
        }
        String normalized = value.replace(' ', '_').replace(':', '_').toLowerCase(Locale.ROOT);
        return normalized.length() > 24 ? normalized.substring(0, 24) : normalized;
    }
}
