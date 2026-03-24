package dev.aicompanion.mod.observation.autonomy;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class StructureDiscoveryReporter {
    public static final int DUNGEON_SCAN_RADIUS = 8;
    public static final int DUNGEON_MIN_MOSSY = 3;
    public static final int DUNGEON_MIN_CHEST = 1;
    public static final Map<String, String> STRUCTURE_INDICATORS = Map.of(
        "bookshelf", "library",
        "spawner", "dungeon",
        "end_portal_frame", "stronghold"
    );

    public Optional<String> detectStructure(List<String> nearbyBlocks) {
        if (nearbyBlocks == null || nearbyBlocks.isEmpty()) {
            return Optional.empty();
        }
        return nearbyBlocks.stream()
            .map(block -> block == null ? "" : block.toLowerCase(Locale.ROOT))
            .filter(STRUCTURE_INDICATORS::containsKey)
            .findFirst()
            .map(block -> "observation:structure:" + STRUCTURE_INDICATORS.get(block));
    }

    public Optional<BlockPos> detectDungeon(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return Optional.empty();
        }
        int mossyCount = 0;
        int chestCount = 0;
        BlockPos chestPos = null;
        for (BlockPos pos : BlockPos.iterate(
            center.add(-DUNGEON_SCAN_RADIUS, -6, -DUNGEON_SCAN_RADIUS),
            center.add(DUNGEON_SCAN_RADIUS, 6, DUNGEON_SCAN_RADIUS)
        )) {
            if (!center.isWithinDistance(pos, DUNGEON_SCAN_RADIUS)) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (state.isOf(Blocks.MOSSY_COBBLESTONE)) {
                mossyCount++;
            }
            if (state.isOf(Blocks.CHEST)) {
                chestCount++;
                if (chestPos == null) {
                    chestPos = pos.toImmutable();
                }
            }
        }
        if (mossyCount < DUNGEON_MIN_MOSSY || chestCount < DUNGEON_MIN_CHEST || chestPos == null) {
            return Optional.empty();
        }
        return Optional.of(chestPos);
    }

    public String emitDungeonCode(BlockPos pos) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        return "observation:dungeon_detected:pos="
            + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ();
    }
}
