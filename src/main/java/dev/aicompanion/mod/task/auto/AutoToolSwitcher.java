package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;

public final class AutoToolSwitcher {
    public static final int TOOL_SWITCH_COOLDOWN_TICKS = 5;
    private static final double EFFICIENCY_WEIGHT = 0.5D;
    private static final double DURABILITY_WEIGHT = 0.3D;
    private static final double ENCHANT_WEIGHT = 0.2D;

    public Optional<Integer> selectBestTool(CompanionEntity companion, Block targetBlock) {
        if (companion == null || companion.getInventoryController() == null || targetBlock == null) {
            return Optional.empty();
        }
        String requiredTool = inferTool(targetBlock);
        if (requiredTool.isBlank()) {
            return Optional.empty();
        }
        return companion.getInventoryController().countMatchingTarget(requiredTool) > 0
            ? Optional.of(slotFor(requiredTool, score(requiredTool)))
            : Optional.empty();
    }

    private static String inferTool(Block targetBlock) {
        String blockId = Registries.BLOCK.getId(targetBlock).getPath().toLowerCase(Locale.ROOT);
        if (blockId.contains("stone") || blockId.contains("ore") || blockId.contains("deepslate")) {
            return "pickaxe";
        }
        if (blockId.contains("log") || blockId.contains("wood") || blockId.contains("plank")) {
            return "axe";
        }
        if (blockId.contains("dirt") || blockId.contains("grass") || blockId.contains("sand")) {
            return "shovel";
        }
        return "";
    }

    private static double score(String tool) {
        double efficiency = switch (tool) {
            case "pickaxe" -> 1.0D;
            case "axe" -> 0.8D;
            case "shovel" -> 0.75D;
            default -> 0.4D;
        };
        double durability = switch (tool) {
            case "pickaxe" -> 0.8D;
            case "axe" -> 0.7D;
            case "shovel" -> 0.6D;
            default -> 0.4D;
        };
        double enchant = "pickaxe".equals(tool) ? 0.7D : 0.5D;
        return (efficiency * EFFICIENCY_WEIGHT) + (durability * DURABILITY_WEIGHT) + (enchant * ENCHANT_WEIGHT);
    }

    private static int slotFor(String tool, double score) {
        if (score < 0.5D) {
            return 0;
        }
        return switch (tool) {
            case "pickaxe" -> 0;
            case "axe" -> 1;
            case "shovel" -> 2;
            default -> 0;
        };
    }
}
