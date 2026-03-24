package dev.aicompanion.mod.task.auto;

import java.util.Map;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoStructureNoter {
    public static final int STRUCTURE_NOTE_RADIUS = 64;
    private static final Map<Block, String> STRUCTURE_SIGNATURES = Map.of(
        Blocks.CHISELED_SANDSTONE, "desert_temple",
        Blocks.MOSSY_COBBLESTONE, "dungeon",
        Blocks.BOOKSHELF, "library"
    );
    private static final String NOTE_PREFIX = "structure";

    public Optional<String> noteStructure(ServerWorld world, BlockPos pos, int radius) {
        if (world == null || pos == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, radius);
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos candidate = pos.add(x, y, z);
                    String structureId = STRUCTURE_SIGNATURES.get(world.getBlockState(candidate).getBlock());
                    if (structureId != null) {
                        return Optional.of(NOTE_PREFIX + ":" + structureId + ":x=" + candidate.getX() + ":y=" + candidate.getY() + ":z=" + candidate.getZ());
                    }
                }
            }
        }
        return Optional.empty();
    }
}
