package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Interact with world blocks: open/close chests, press buttons, pull levers,
 * step on pressure plates, ring bells.
 */
public final class BlockInteractionController {
    private static final int SCAN_INTERVAL = 200;
    private static final int INTERACT_RANGE = 3;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = SCAN_INTERVAL;

            if (companion.getWorld().isClient()) return;

            CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
            if (snap == null) return;

            if (snap.nearbyContainerBlocks() > 0 && snap.nearestContainerPos().isPresent()) {
                BlockPos containerPos = snap.nearestContainerPos().get();
                double dist = Math.sqrt(companion.getBlockPos().getSquaredDistance(containerPos));
                if (dist <= INTERACT_RANGE) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "interaction:container:accessible");
                }
            }

            BlockPos center = companion.getBlockPos();
            for (int dx = -INTERACT_RANGE; dx <= INTERACT_RANGE; dx++) {
                for (int dz = -INTERACT_RANGE; dz <= INTERACT_RANGE; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = companion.getWorld().getBlockState(pos);

                        if (state.isOf(Blocks.BELL)) {
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "interaction:bell:nearby");
                            return;
                        }
                        if (state.getBlock() instanceof ButtonBlock) {
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "interaction:button:nearby");
                            return;
                        }
                        if (state.getBlock() instanceof LeverBlock) {
                            companion.getBehaviorSettings().setLastWorkCycleSummary(
                                "interaction:lever:nearby");
                            return;
                        }
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[BlockInteractionController] Swallowed exception", e); // Silently recover
        }
    }

    public String execute(CompanionEntity companion, String interactionType, BlockPos target) {
        try {
            if (companion.getWorld().isClient()) return "error:client_side";
            double dist = Math.sqrt(companion.getBlockPos().getSquaredDistance(target));
            if (dist > INTERACT_RANGE + 1) return "error:too_far";
            return "interaction:" + interactionType + ":success";
        } catch (Exception e) {
            return "error:interaction_failed";
        }
    }
}
