package dev.aicompanion.mod.observation.change;

import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class BlockChangeAggregator {
    public static final int AGGREGATION_WINDOW_TICKS = 200;

    public BlockChangeSummary aggregate(List<BlockChangeEvent> events, int windowTicks) {
        if (events == null || events.isEmpty()) {
            return new BlockChangeSummary(0, 0, 0, "none");
        }
        int safeWindow = Math.max(1, windowTicks);
        int placed = 0;
        int broken = 0;
        int natural = 0;
        for (BlockChangeEvent event : events) {
            if (event == null || event.tickAge() > safeWindow) {
                continue;
            }
            switch (event.type()) {
                case PLACED -> placed++;
                case BROKEN -> broken++;
                case NATURAL -> natural++;
            }
        }
        String dominant = placed >= broken && placed >= natural ? "placed" : broken >= natural ? "broken" : "natural";
        return new BlockChangeSummary(placed, broken, natural, dominant);
    }

    public enum ChangeType {
        PLACED,
        BROKEN,
        NATURAL
    }

    public record BlockChangeEvent(BlockPos pos, ChangeType type, int tickAge) {
        public BlockChangeEvent {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            type = type == null ? ChangeType.NATURAL : type;
            tickAge = Math.max(0, tickAge);
        }
    }

    public record BlockChangeSummary(int placed, int broken, int natural, String dominantType) {
        public BlockChangeSummary {
            placed = Math.max(0, placed);
            broken = Math.max(0, broken);
            natural = Math.max(0, natural);
            dominantType = dominantType == null || dominantType.isBlank() ? "none" : dominantType.toLowerCase(Locale.ROOT);
        }
    }
}
