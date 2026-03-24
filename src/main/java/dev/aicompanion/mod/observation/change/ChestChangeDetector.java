package dev.aicompanion.mod.observation.change;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

public final class ChestChangeDetector {
    public static final int CHEST_SCAN_INTERVAL_TICKS = 100;
    private static final String ADDED = "added";
    private static final String REMOVED = "removed";

    private final Map<String, Map<String, Integer>> snapshots = new LinkedHashMap<>();

    public List<ChestChange> detectChanges(CompanionEntity companion, BlockPos chestPos) {
        if (companion == null || chestPos == null) {
            return List.of();
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(chestPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return List.of();
        }
        String snapshotKey = companion.getUuid() + ":" + chestPos.toShortString();
        Map<String, Integer> current = snapshotInventory(inventory);
        List<ChestChange> changes = detectChanges(this.snapshots.get(snapshotKey), current, chestPos);
        this.snapshots.put(snapshotKey, current);
        return changes;
    }

    static List<ChestChange> detectChanges(Map<String, Integer> previous, Map<String, Integer> current, BlockPos chestPos) {
        if (current == null || chestPos == null) {
            return List.of();
        }
        if (previous == null || previous.isEmpty()) {
            return List.of();
        }
        List<ChestChange> changes = new ArrayList<>();
        Map<String, Integer> merged = new LinkedHashMap<>(previous);
        merged.putAll(current);
        for (String itemId : merged.keySet()) {
            int before = previous.getOrDefault(itemId, 0);
            int after = current.getOrDefault(itemId, 0);
            if (after > before) {
                changes.add(new ChestChange(chestPos, itemId, ADDED, after - before));
            } else if (after < before) {
                changes.add(new ChestChange(chestPos, itemId, REMOVED, before - after));
            }
        }
        return List.copyOf(changes);
    }

    private static Map<String, Integer> snapshotInventory(Inventory inventory) {
        Map<String, Integer> snapshot = new LinkedHashMap<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            snapshot.merge(itemId, stack.getCount(), Integer::sum);
        }
        return snapshot;
    }

    public record ChestChange(BlockPos chestPos, String itemId, String changeType, int countDelta) {
        public ChestChange {
            chestPos = chestPos == null ? BlockPos.ORIGIN : chestPos.toImmutable();
            itemId = itemId == null || itemId.isBlank() ? "unknown_item" : itemId;
            changeType = changeType == null || changeType.isBlank() ? ADDED : changeType;
            countDelta = Math.max(0, countDelta);
        }
    }
}
