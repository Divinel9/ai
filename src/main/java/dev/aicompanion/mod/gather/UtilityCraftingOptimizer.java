package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilityCraftingOptimizer {
    static final int CRAFTING_STATION_SCAN_RADIUS = 16;
    static final int MAX_CRAFT_BATCH = 64;
    static final double MATERIAL_BUFFER = 1.1D;

    String optimize(String targetItem, Map<String, Integer> materials) {
        boolean craftable = canCraft(targetItem, materials);
        return "utility:craft_optimize:item=" + normalize(targetItem) + ":craftable=" + craftable;
    }

    boolean canCraft(String item, Map<String, Integer> available) {
        Map<String, Integer> required = getMaterialsNeeded(item, 1);
        Map<String, Integer> safeAvailable = available == null ? Map.of() : available;
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            if (safeAvailable.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    Map<String, Integer> getMaterialsNeeded(String item, int quantity) {
        int safeQuantity = Math.max(1, Math.min(MAX_CRAFT_BATCH, quantity));
        String normalized = normalize(item);
        Map<String, Integer> materials = new HashMap<>();
        switch (normalized) {
            case "torch" -> {
                materials.put("coal", safeQuantity);
                materials.put("stick", safeQuantity);
            }
            case "bread" -> materials.put("wheat", safeQuantity * 3);
            case "chest" -> materials.put("planks", safeQuantity * 8);
            case "ladder" -> materials.put("stick", safeQuantity * 7);
            case "campfire" -> {
                materials.put("stick", safeQuantity * 3);
                materials.put("coal", safeQuantity);
                materials.put("log", safeQuantity * 3);
            }
            default -> materials.put(normalized, safeQuantity);
        }
        return materials;
    }

    int maxCraftable(String item, Map<String, Integer> available) {
        Map<String, Integer> required = getMaterialsNeeded(item, 1);
        Map<String, Integer> safeAvailable = available == null ? Map.of() : available;
        int craftable = MAX_CRAFT_BATCH;
        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            int owned = safeAvailable.getOrDefault(entry.getKey(), 0);
            craftable = Math.min(craftable, (int) Math.floor(owned / Math.max(1.0D, entry.getValue() * MATERIAL_BUFFER)));
        }
        return Math.max(0, craftable);
    }

    List<String> getCraftingOrder(List<String> items) {
        return items == null ? List.of() : items.stream().map(this::normalize).distinct().toList();
    }

    String emitCode(String item, int craftable) {
        return "utility:craft:item=" + normalize(item) + ":count=" + Math.max(0, craftable);
    }

    String emitCode(BlockPos workstationPos, boolean craftable) {
        BlockPos pos = workstationPos == null ? BlockPos.ORIGIN : workstationPos;
        return "utility:crafting:pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ()
            + ":craftable=" + craftable;
    }

    String emitCode(BlockPos workstationPos, boolean craftable, String context, int failureCount) {
        BlockPos pos = workstationPos == null ? BlockPos.ORIGIN : workstationPos;
        String normalizedContext = normalize(context);
        return "utility:crafting:pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ()
            + ":craftable=" + craftable
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + craftingMode(craftable, normalizedContext)
            + ":focus=" + craftingFocus(normalizedContext);
    }

    int scoreCraftingAccessibility(BlockPos pos, ServerWorld world) {
        if (world == null) {
            return 0;
        }
        BlockPos origin = pos == null ? world.getSpawnPos() : pos;
        int score = 0;
        for (BlockPos check : BlockPos.iterate(origin.add(-CRAFTING_STATION_SCAN_RADIUS, 0, -CRAFTING_STATION_SCAN_RADIUS), origin.add(CRAFTING_STATION_SCAN_RADIUS, 0, CRAFTING_STATION_SCAN_RADIUS))) {
            if (world.getBlockState(check).isOf(Blocks.CRAFTING_TABLE)
                || world.getBlockState(check).isOf(Blocks.FURNACE)
                || world.getBlockState(check).isOf(Blocks.SMITHING_TABLE)) {
                score += 5;
            }
        }
        return score;
    }

    private String craftingMode(boolean craftable, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return craftable ? "craft" : "prepare";
    }

    private String craftingFocus(String context) {
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "crafting";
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
