package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ResourceStorageAnalyzer {
    static final int SCAN_RADIUS = 16;
    static final double OVERFLOW_THRESHOLD = 0.9D;
    static final double LOW_THRESHOLD = 0.2D;
    static final int MAX_ANALYZED_CHESTS = 32;

    record StorageStatus(BlockPos position, int usedSlots, int totalSlots, double fillRatio, String statusCode) {}
    record StorageSummary(List<StorageStatus> chests, int totalUsedSlots, int totalCapacity, double overallFillRatio, String statusCode) {}

    StorageSummary analyzeNearby(ServerWorld world, BlockPos center) {
        try {
            if (world == null || center == null) {
                return new StorageSummary(List.of(), 0, 0, 0.0D, "storage:error:null");
            }
            List<StorageStatus> chests = new ArrayList<>();
            int totalUsed = 0;
            int totalCap = 0;
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                for (int dy = -4; dy <= 4; dy++) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                        if (chests.size() >= MAX_ANALYZED_CHESTS) {
                            break;
                        }
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockEntity be = world.getBlockEntity(pos);
                        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) {
                            Inventory inv = (Inventory) be;
                            int used = countUsedSlots(inv);
                            int total = inv.size();
                            double ratio = total > 0 ? (double) used / total : 0.0D;
                            String code = ratio >= OVERFLOW_THRESHOLD ? "storage:full" : ratio <= LOW_THRESHOLD ? "storage:empty" : "storage:partial";
                            chests.add(new StorageStatus(pos, used, total, ratio, code));
                            totalUsed += used;
                            totalCap += total;
                        }
                    }
                }
            }
            double overallRatio = totalCap > 0 ? (double) totalUsed / totalCap : 0.0D;
            String overallCode = chests.isEmpty() ? "storage:none_found" : "storage:analyzed:chests=" + chests.size();
            return new StorageSummary(chests, totalUsed, totalCap, overallRatio, overallCode);
        } catch (Exception e) {
            return new StorageSummary(List.of(), 0, 0, 0.0D, "storage:error:" + e.getMessage());
        }
    }

    Map<String, Integer> inventoryContents(ServerWorld world, BlockPos chestPos) {
        try {
            if (world == null || chestPos == null) {
                return Map.of();
            }
            BlockEntity be = world.getBlockEntity(chestPos);
            if (!(be instanceof Inventory inv)) {
                return Map.of();
            }
            Map<String, Integer> contents = new LinkedHashMap<>();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack stack = inv.getStack(i);
                if (!stack.isEmpty()) {
                    String name = Registries.ITEM.getId(stack.getItem()).getPath();
                    contents.merge(name, stack.getCount(), Integer::sum);
                }
            }
            return Map.copyOf(contents);
        } catch (Exception e) {
            return Map.of();
        }
    }

    List<String> suggestOrganization(StorageSummary summary) {
        try {
            if (summary == null || summary.chests().isEmpty()) {
                return List.of();
            }
            List<String> suggestions = new ArrayList<>();
            long fullCount = summary.chests().stream().filter(s -> s.fillRatio() >= OVERFLOW_THRESHOLD).count();
            long emptyCount = summary.chests().stream().filter(s -> s.fillRatio() <= LOW_THRESHOLD).count();
            if (fullCount > 0 && emptyCount > 0) {
                suggestions.add("Redistribute items from full chests to empty ones");
            }
            if (summary.overallFillRatio() >= OVERFLOW_THRESHOLD) {
                suggestions.add("Build additional storage - overall capacity near limit");
            }
            if (fullCount > summary.chests().size() / 2) {
                suggestions.add("Consider categorizing chests by resource type");
            }
            return suggestions;
        } catch (Exception e) {
            return List.of();
        }
    }

    String emitCode(StorageSummary summary) {
        if (summary == null) {
            return "storage:none";
        }
        return summary.statusCode();
    }

    private int countUsedSlots(Inventory inv) {
        int count = 0;
        for (int i = 0; i < inv.size(); i++) {
            if (!inv.getStack(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }
}
