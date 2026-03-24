package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class UtilityItemFrameOrganizer {
    static final int FRAME_GLOW_VARIANT = 1;

    String organizeFrames(List<String> items, List<BlockPos> framePositions) {
        List<String> safeItems = items == null ? List.of() : items.stream().map(this::normalize).toList();
        List<BlockPos> safeFrames = framePositions == null ? List.of() : framePositions;
        String first = safeItems.isEmpty() ? "none" : safeItems.getFirst();
        return "utility:item_frame:frames=" + safeFrames.size() + ":first=" + first + ":glow=" + FRAME_GLOW_VARIANT;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
