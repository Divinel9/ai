package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityJukeboxManager {
    static final int DISC_TOTAL_TYPES = 16;
    static final int DEFAULT_DISC_DURATION = 2400;

    List<String> createPlaylist(List<String> discNames) {
        return discNames == null ? List.of() : discNames.stream().limit(DISC_TOTAL_TYPES).map(this::normalize).toList();
    }

    String getNextDisc(int currentIndex, List<String> playlist) {
        List<String> safePlaylist = playlist == null ? List.of() : playlist;
        if (safePlaylist.isEmpty()) {
            return "none";
        }
        int next = Math.floorMod(currentIndex + 1, safePlaylist.size());
        return safePlaylist.get(next);
    }

    String playDisc(String discType) {
        return "utility:jukebox:play=" + normalize(discType);
    }

    int getDiscDuration(String discType) {
        String normalized = normalize(discType);
        if ("pigstep".equals(normalized) || "precipice".equals(normalized)) {
            return 3000;
        }
        return DEFAULT_DISC_DURATION;
    }

    boolean shouldPlay(boolean isNight, double companionMood) {
        return isNight || companionMood >= 0.6D;
    }

    String emitCode(String disc, int duration) {
        return "utility:jukebox:disc=" + normalize(disc) + ":duration=" + Math.max(0, duration);
    }

    String emitCode(BlockPos pos, String discId) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return "utility:jukebox:pos=" + target.getX() + "," + target.getY() + "," + target.getZ() + ":disc=" + normalize(discId);
    }

    String emitCode(BlockPos pos, String discId, String context, int failureCount) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String disc = normalize(discId);
        String normalizedContext = normalize(context);
        return "utility:jukebox:pos=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":disc=" + disc
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + jukeboxMode(normalizedContext)
            + ":focus=" + jukeboxFocus(normalizedContext);
    }

    String emitPlaylistCode(List<String> playlist) {
        List<String> safePlaylist = playlist == null ? List.of() : playlist;
        String first = safePlaylist.isEmpty() ? "none" : safePlaylist.getFirst();
        return "utility:jukebox_playlist:size=" + safePlaylist.size() + ":first=" + first;
    }

    private String normalize(String discId) {
        return discId == null || discId.isBlank() ? "none" : discId.toLowerCase(Locale.ROOT);
    }

    private String jukeboxMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "quiet";
        }
        if (containsAny(context, "failure", "failed", "error", "missing", "no_disc")) {
            return "retry";
        }
        if (containsAny(context, "night", "sleep")) {
            return "ambient";
        }
        return "play";
    }

    private String jukeboxFocus(String context) {
        if (containsAny(context, "music", "disc", "jukebox")) {
            return "media";
        }
        if (containsAny(context, "night", "sleep")) {
            return "ambient";
        }
        return "utility";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
