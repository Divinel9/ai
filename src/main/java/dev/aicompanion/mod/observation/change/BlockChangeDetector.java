package dev.aicompanion.mod.observation.change;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class BlockChangeDetector {
    public static final int RAPID_CHANGE_THRESHOLD = 10;
    public static final int RAPID_CHANGE_WINDOW_TICKS = 100;

    public List<BlockChange> detectChanges(Map<BlockPos, String> previous, Map<BlockPos, String> current) {
        Map<BlockPos, String> left = previous == null ? Map.of() : previous;
        Map<BlockPos, String> right = current == null ? Map.of() : current;
        Set<BlockPos> positions = new LinkedHashSet<>();
        positions.addAll(left.keySet());
        positions.addAll(right.keySet());
        List<BlockChange> changes = new ArrayList<>();
        for (BlockPos pos : positions) {
            String from = left.getOrDefault(pos, "air");
            String to = right.getOrDefault(pos, "air");
            if (!Objects.equals(from, to)) {
                changes.add(new BlockChange(pos.toImmutable(), from, to));
            }
        }
        return List.copyOf(changes);
    }

    public String emitChangeCode(BlockChange change) {
        if (change == null || change.pos() == null) {
            return "";
        }
        BlockPos pos = change.pos();
        return "observation:block_change:type=" + classify(change)
            + ":pos="
            + pos.getX() + "," + pos.getY() + "," + pos.getZ()
            + ":from=" + change.from()
            + ":to=" + change.to();
    }

    public String classify(BlockChange change) {
        if (change == null) {
            return "natural";
        }
        String from = change.from() == null ? "air" : change.from();
        String to = change.to() == null ? "air" : change.to();
        if ("air".equals(from) && !"air".equals(to)) {
            return "placed";
        }
        if (!"air".equals(from) && "air".equals(to)) {
            return "broken";
        }
        return "natural";
    }

    public Optional<String> detectRapidChange(int changeCount, long elapsedTicks) {
        if (elapsedTicks > RAPID_CHANGE_WINDOW_TICKS || changeCount < RAPID_CHANGE_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of("observation:rapid_block_change:rate=" + changeCount);
    }

    public record BlockChange(BlockPos pos, String from, String to) {
    }
}
