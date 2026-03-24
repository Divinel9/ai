package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class EquipmentManager {
    static final double REPLACE_THRESHOLD = 0.1D;
    static final double REPAIR_THRESHOLD = 0.3D;
    static final int TOOL_LOW_THRESHOLD = 5;
    static final int AUTO_SWAP_THRESHOLD = 10;
    static final double UPGRADE_SCORE_THRESHOLD = 1.5D;
    static final double CURRENT_DURABILITY_PENALTY_PCT = 0.5D;
    private static final Map<String, Integer> TIER_ORDER = Map.of(
        "wooden", 1,
        "stone", 2,
        "iron", 3,
        "diamond", 4,
        "netherite", 5
    );

    enum EquipmentStatus { OK, REPAIR, REPLACE }

    public double getToolDurability(ItemStack tool) {
        if (tool == null || tool.isEmpty() || !tool.isDamageable() || tool.getMaxDamage() <= 0) {
            return 1.0D;
        }
        int remaining = Math.max(0, tool.getMaxDamage() - tool.getDamage());
        return remaining / (double) tool.getMaxDamage();
    }

    public EquipmentStatus checkEquipment(int durability, int maxDurability) {
        if (maxDurability <= 0) {
            return EquipmentStatus.OK;
        }
        double ratio = durability / (double) maxDurability;
        if (ratio <= REPLACE_THRESHOLD) {
            return EquipmentStatus.REPLACE;
        }
        if (ratio <= REPAIR_THRESHOLD) {
            return EquipmentStatus.REPAIR;
        }
        return EquipmentStatus.OK;
    }

    public String checkToolLow(ItemStack tool) {
        if (tool == null || tool.isEmpty() || !tool.isDamageable()) {
            return null;
        }
        String itemId = Registries.ITEM.getId(tool.getItem()).getPath();
        if (!(itemId.contains("pickaxe") || itemId.contains("shovel") || itemId.contains("axe"))) {
            return null;
        }
        int remaining = Math.max(0, tool.getMaxDamage() - tool.getDamage());
        if (remaining > TOOL_LOW_THRESHOLD) {
            return null;
        }
        String toolKind = itemId.contains("pickaxe") ? "pickaxe" : itemId.contains("shovel") ? "shovel" : "axe";
        return "dig:tool_low:" + toolKind + ":" + remaining;
    }

    public String selectBestTool(Block targetBlock) {
        if (targetBlock == null) {
            return "pickaxe";
        }
        return selectBestToolId(Registries.BLOCK.getId(targetBlock).getPath());
    }

    public static String selectBestToolId(String blockId) {
        String normalized = blockId == null ? "" : blockId.toLowerCase(Locale.ROOT);
        if (normalized.contains("log")
            || normalized.contains("wood")
            || normalized.contains("planks")
            || normalized.contains("bookshelf")
            || normalized.contains("pumpkin")
            || normalized.contains("melon")) {
            return "axe";
        }
        if (normalized.contains("dirt")
            || normalized.contains("sand")
            || normalized.contains("gravel")
            || normalized.contains("clay")
            || normalized.contains("snow")
            || normalized.contains("grass")
            || normalized.contains("path")) {
            return "shovel";
        }
        return "pickaxe";
    }

    public String emitEquipmentCode(String itemId, EquipmentStatus status) {
        return "survival:equipment:item=" + (itemId == null || itemId.isBlank() ? "item" : itemId) + ":status=" + status.name().toLowerCase(Locale.ROOT);
    }

    public Optional<ItemStack> autoSwapTool(ItemStack current, List<ItemStack> inventory) {
        if (current == null || current.isEmpty() || inventory == null || inventory.isEmpty()) {
            return Optional.empty();
        }
        String currentId = Registries.ITEM.getId(current.getItem()).getPath();
        String currentKind = toolKind(currentId);
        if (currentKind.isBlank()) {
            return Optional.empty();
        }
        int remaining = current.isDamageable() ? Math.max(0, current.getMaxDamage() - current.getDamage()) : Integer.MAX_VALUE;
        if (remaining > AUTO_SWAP_THRESHOLD) {
            return Optional.empty();
        }
        return inventory.stream()
            .filter(candidate -> !candidate.isEmpty())
            .filter(candidate -> currentKind.equals(toolKind(Registries.ITEM.getId(candidate.getItem()).getPath())))
            .filter(candidate -> toolTier(Registries.ITEM.getId(candidate.getItem()).getPath()) >= toolTier(currentId))
            .max((left, right) -> Integer.compare(
                toolTier(Registries.ITEM.getId(left.getItem()).getPath()),
                toolTier(Registries.ITEM.getId(right.getItem()).getPath())
            ))
            .map(ItemStack::copy);
    }

    public String detectUpgrade(ItemStack current, ItemStack candidate) {
        if (current == null || current.isEmpty() || candidate == null || candidate.isEmpty()) {
            return "";
        }
        String currentId = Registries.ITEM.getId(current.getItem()).getPath();
        String candidateId = Registries.ITEM.getId(candidate.getItem()).getPath();
        if (!toolKind(currentId).equals(toolKind(candidateId))) {
            return "";
        }
        if (toolTier(candidateId) <= toolTier(currentId)) {
            return "";
        }
        return "equip:upgrade:" + candidateId;
    }

    public boolean evaluateEquipmentUpgrade(ItemStack current, ItemStack candidate) {
        if (current == null || current.isEmpty() || candidate == null || candidate.isEmpty()) {
            return false;
        }
        String currentId = Registries.ITEM.getId(current.getItem()).getPath();
        String candidateId = Registries.ITEM.getId(candidate.getItem()).getPath();
        if (!toolKind(currentId).equals(toolKind(candidateId))) {
            return false;
        }
        double score = toolTier(candidateId) - toolTier(currentId);
        if (candidate.isDamageable()) {
            score += getToolDurability(candidate);
        }
        if (current.isDamageable()) {
            score -= getToolDurability(current) * CURRENT_DURABILITY_PENALTY_PCT;
        }
        return score >= UPGRADE_SCORE_THRESHOLD;
    }

    private static String toolKind(String itemId) {
        String normalized = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        if (normalized.contains("pickaxe")) {
            return "pickaxe";
        }
        if (normalized.contains("shovel")) {
            return "shovel";
        }
        if (normalized.contains("axe")) {
            return "axe";
        }
        return "";
    }

    private static int toolTier(String itemId) {
        String normalized = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Integer> entry : TIER_ORDER.entrySet()) {
            if (normalized.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return 0;
    }
}
