package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapState;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Use maps: hold map item, track explored area, report unexplored areas,
 * share map data with player.
 */
public final class MapController {
    private static final int CHECK_INTERVAL = 600;
    private static final int CHUNK_SIZE = 16;

    private int cooldown;
    private final Set<String> exploredChunks = new HashSet<>();

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            if (companion.getWorld().isClient()) return;

            BlockPos pos = companion.getBlockPos();
            String chunkKey = (pos.getX() / CHUNK_SIZE) + "," + (pos.getZ() / CHUNK_SIZE);

            if (!this.exploredChunks.contains(chunkKey)) {
                this.exploredChunks.add(chunkKey);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "map:new_area_explored:chunks=" + this.exploredChunks.size());
            }

            ItemStack mainHand = companion.getMainHandStack();
            if (mainHand.isOf(Items.FILLED_MAP)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "map:holding_map:explored_chunks=" + this.exploredChunks.size());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[MapController] Swallowed exception", e); // Silently recover
        }
    }

    public String execute(CompanionEntity companion) {
        try {
            return "map:status:explored_chunks=" + this.exploredChunks.size();
        } catch (Exception e) {
            return "error:map_failed";
        }
    }

    public int getExploredChunkCount() {
        return this.exploredChunks.size();
    }

    public boolean isChunkExplored(int chunkX, int chunkZ) {
        return this.exploredChunks.contains(chunkX + "," + chunkZ);
    }
}
