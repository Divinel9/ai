package dev.aicompanion.mod.observation.player;

import dev.aicompanion.mod.memory.InventoryDeltaAnalyzer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;

public final class PlayerInventoryTracker {
    public static final int INVENTORY_TRACK_INTERVAL = 40;

    private final Map<UUID, String> previousInventoryByPlayer = new LinkedHashMap<>();

    public InventoryDelta trackChanges(PlayerEntity player) {
        if (player == null) {
            return new InventoryDelta(0, 0, 0, false, false);
        }
        String currentSummary = InventoryDeltaAnalyzer.summarizeInventory(player.getInventory());
        String previousSummary = this.previousInventoryByPlayer.getOrDefault(player.getUuid(), "empty");
        this.previousInventoryByPlayer.put(player.getUuid(), currentSummary);
        return trackChanges(previousSummary, currentSummary);
    }

    static InventoryDelta trackChanges(String previousSummary, String currentSummary) {
        InventoryDeltaAnalyzer.InventoryDelta delta = InventoryDeltaAnalyzer.compare(previousSummary, currentSummary, "");
        return new InventoryDelta(
            delta.totalGain(),
            delta.totalLoss(),
            delta.netChange(),
            delta.totalGain() > 0,
            delta.totalLoss() > 0
        );
    }

    public record InventoryDelta(int gainedItems, int consumedItems, int netChange, boolean acquired, boolean consumed) {}
}
