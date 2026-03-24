package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class PenDesigner {
    static final int BLOCKS_PER_ANIMAL = 4;
    static final int MIN_PEN_SIZE = 16;
    static final int COW_SPACE = 4;
    static final int CHICKEN_SPACE = 2;
    static final int SHEEP_SPACE = 3;

    record BlockPlacement(String blockType, BlockPos pos) {}
    record PenBlueprint(int width, int depth, List<BlockPlacement> blocks) {}

    PenBlueprint designPen(String animalType, int capacity) {
        int area = Math.max(MIN_PEN_SIZE, BLOCKS_PER_ANIMAL * Math.max(1, capacity));
        int width = (int) Math.ceil(Math.sqrt(area));
        int depth = (int) Math.ceil(area / (double) width);
        List<BlockPlacement> blocks = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean edge = x == 0 || z == 0 || x == width - 1 || z == depth - 1;
                if (edge) {
                    blocks.add(new BlockPlacement("fence", new BlockPos(x, 0, z)));
                }
            }
        }
        blocks.add(new BlockPlacement("gate", new BlockPos(width / 2, 0, 0)));
        blocks.add(new BlockPlacement("water", new BlockPos(width / 2, 0, depth / 2)));
        blocks.add(new BlockPlacement("trough", new BlockPos(Math.max(0, width / 2 - 1), 0, depth / 2)));
        return new PenBlueprint(width, depth, blocks);
    }

    String emitCode(String animalType, PenBlueprint blueprint) {
        PenBlueprint normalized = blueprint == null ? new PenBlueprint(0, 0, List.of()) : blueprint;
        return "animal:pen_design:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT))
            + ":size=" + Math.max(0, normalized.width() * normalized.depth())
            + ":blocks=" + normalized.blocks().size();
    }

    int getSpacePerAnimal(String animalType) {
        String normalized = animalType == null ? "" : animalType.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "cow", "pig" -> COW_SPACE;
            case "chicken" -> CHICKEN_SPACE;
            case "sheep" -> SHEEP_SPACE;
            default -> 3;
        };
    }
}
