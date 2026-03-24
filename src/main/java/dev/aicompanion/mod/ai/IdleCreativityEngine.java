package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

import java.util.Random;

/**
 * Creative behaviors when idle.
 * Rearrange flowers, build small decorations, organize nearby blocks.
 */
public final class IdleCreativityEngine {

    private static final int CREATIVITY_INTERVAL_MIN = 600;
    private static final int CREATIVITY_INTERVAL_MAX = 1800;
    private static final double CREATIVITY_RADIUS = 5.0;
    private static final int MAX_ACTIONS_PER_SESSION = 3;

    private int cooldown;
    private int actionsThisSession;
    private final Random random = new Random();
    private String lastCreativeAction = "";

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }

            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null || snapshot.isDangerous() || snapshot.isNight()) {
                return;
            }

            if (companion.getTarget() != null) {
                return;
            }

            if (this.actionsThisSession >= MAX_ACTIONS_PER_SESSION) {
                this.actionsThisSession = 0;
                this.cooldown = nextInterval();
                return;
            }

            String action = selectCreativeAction(companion);
            if (!action.isEmpty()) {
                this.lastCreativeAction = action;
                this.actionsThisSession++;
                companion.getBehaviorSettings().setLastWorkCycleSummary("creativity:" + action);
            }

            this.cooldown = nextInterval() / MAX_ACTIONS_PER_SESSION;
        } catch (Exception e) {
            this.cooldown = CREATIVITY_INTERVAL_MIN;
        }
    }

    private String selectCreativeAction(CompanionEntity companion) {
        int choice = this.random.nextInt(4);
        return switch (choice) {
            case 0 -> tryLookAtFlowers(companion);
            case 1 -> tryOrganizeArea(companion);
            case 2 -> tryAdmireView(companion);
            case 3 -> tryInspectBlocks(companion);
            default -> "";
        };
    }

    private String tryLookAtFlowers(CompanionEntity companion) {
        BlockPos pos = companion.getBlockPos();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                BlockPos check = pos.add(dx, 0, dz);
                BlockState state = companion.getWorld().getBlockState(check);
                if (state.isOf(Blocks.DANDELION) || state.isOf(Blocks.POPPY)
                    || state.isOf(Blocks.BLUE_ORCHID) || state.isOf(Blocks.CORNFLOWER)) {
                    companion.getLookControl().lookAt(check.getX() + 0.5, check.getY() + 0.5, check.getZ() + 0.5);
                    return "admire_flower";
                }
            }
        }
        return "";
    }

    private String tryOrganizeArea(CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot != null && snapshot.nearbyDroppedItemCount() > 0) {
            return "notice_items";
        }
        return "";
    }

    private String tryAdmireView(CompanionEntity companion) {
        if (companion.getBlockPos().getY() > 100) {
            float yaw = this.random.nextFloat() * 360.0F - 180.0F;
            companion.setYaw(yaw);
            return "admire_view";
        }
        return "";
    }

    private String tryInspectBlocks(CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot != null && snapshot.nearbyWorkstationBlocks() > 0) {
            return "inspect_workstation";
        }
        return "";
    }

    private int nextInterval() {
        return CREATIVITY_INTERVAL_MIN
            + this.random.nextInt(CREATIVITY_INTERVAL_MAX - CREATIVITY_INTERVAL_MIN);
    }

    public String getLastCreativeAction() {
        return this.lastCreativeAction;
    }

    public void reset() {
        this.cooldown = 0;
        this.actionsThisSession = 0;
        this.lastCreativeAction = "";
    }
}
