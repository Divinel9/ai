package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class AutoDepositor {
    public static final boolean DEPOSIT_KEEP_ESSENTIALS = true;
    private static final int MIN_KEEP_TORCH = 16;
    private static final int MIN_KEEP_FOOD = 4;

    public DepositPlan planDeposit(CompanionEntity companion, BlockPos storagePos) {
        Map<String, Integer> deposits = new LinkedHashMap<>();
        if (companion == null || companion.getInventoryController() == null) {
            return new DepositPlan(storagePos == null ? BlockPos.ORIGIN : storagePos.toImmutable(), Map.of());
        }
        collectDeposit(deposits, "ore", companion.getInventoryController().countMatchingTarget("ore"), 0);
        collectDeposit(deposits, "ingot", companion.getInventoryController().countMatchingTarget("ingot"), 0);
        collectDeposit(deposits, "cobblestone", companion.getInventoryController().countMatchingTarget("cobblestone"), 0);
        collectDeposit(deposits, "torch", companion.getInventoryController().countMatchingTarget("torch"), MIN_KEEP_TORCH);
        collectDeposit(deposits, "bread", companion.getInventoryController().countMatchingTarget("bread"), MIN_KEEP_FOOD);
        return new DepositPlan(storagePos == null ? BlockPos.ORIGIN : storagePos.toImmutable(), Map.copyOf(deposits));
    }

    private static void collectDeposit(Map<String, Integer> deposits, String item, int total, int keepMinimum) {
        int depositCount = Math.max(0, total - keepMinimum);
        if (depositCount > 0) {
            deposits.put(item, depositCount);
        }
    }

    public record DepositPlan(BlockPos storagePos, Map<String, Integer> deposits) {
        public DepositPlan {
            storagePos = storagePos == null ? BlockPos.ORIGIN : storagePos.toImmutable();
            deposits = deposits == null ? Map.of() : Map.copyOf(deposits);
        }
    }
}
