package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/**
 * Cooperate with player activities.
 * Detects what the player is doing (building, mining, farming) and auto-assists.
 */
public final class AutonomousCooperationEngine {
    private static final long CHECK_INTERVAL_TICKS = 40L;
    private static final double ASSIST_RANGE = 8.0D;
    private static final double FOLLOW_SPEED = 1.0D;

    private PlayerActivity detectedActivity = PlayerActivity.IDLE;
    private long lastCheckTick;
    private long activityStartTick;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) return -1;

            PlayerActivity newActivity = detectPlayerActivity(owner);
            if (newActivity != detectedActivity) {
                detectedActivity = newActivity;
                activityStartTick = gameTime;
            }

            return autoAssist(companion, owner, newActivity);
        } catch (Exception e) {
            return -99;
        }
    }

    public PlayerActivity getDetectedActivity() {
        return detectedActivity;
    }

    public PlayerActivity detectPlayerActivity(ServerPlayerEntity player) {
        try {
            if (player == null) return PlayerActivity.IDLE;

            ItemStack mainHand = player.getMainHandStack();
            if (mainHand.isEmpty()) return PlayerActivity.IDLE;

            if (mainHand.getItem() instanceof MiningToolItem) {
                return PlayerActivity.MINING;
            }

            String itemName = mainHand.getItem().toString().toLowerCase(Locale.ROOT);
            if (itemName.contains("hoe")) return PlayerActivity.FARMING;
            if (itemName.contains("sword") || itemName.contains("bow") || itemName.contains("crossbow")) {
                return PlayerActivity.COMBAT;
            }
            if (itemName.contains("axe")) return PlayerActivity.WOODCUTTING;

            BlockPos lookingAt = player.getBlockPos().offset(player.getHorizontalFacing());
            BlockState state = player.getWorld().getBlockState(lookingAt);
            if (state.getBlock() instanceof CropBlock) return PlayerActivity.FARMING;

            if (player.isSprinting()) return PlayerActivity.EXPLORING;

            return PlayerActivity.IDLE;
        } catch (Exception e) {
            return PlayerActivity.IDLE;
        }
    }

    private int autoAssist(CompanionEntity companion, ServerPlayerEntity owner, PlayerActivity activity) {
        try {
            if (activity == PlayerActivity.IDLE) return 0;

            double distance = companion.squaredDistanceTo(owner);
            if (distance > ASSIST_RANGE * ASSIST_RANGE) {
                companion.getNavigation().startMovingTo(
                    owner.getX(), owner.getY(), owner.getZ(), FOLLOW_SPEED * 1.2D);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "coop:approaching:activity=" + activity.name().toLowerCase(Locale.ROOT));
                return 1;
            }

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "coop:assisting:activity=" + activity.name().toLowerCase(Locale.ROOT));
            return 2;
        } catch (Exception e) {
            return -99;
        }
    }

    public String getAssistanceDescription() {
        return switch (detectedActivity) {
            case MINING -> "Helping mine nearby blocks";
            case FARMING -> "Helping with farm work";
            case COMBAT -> "Fighting alongside player";
            case WOODCUTTING -> "Chopping nearby trees";
            case EXPLORING -> "Scouting ahead";
            case BUILDING -> "Gathering materials";
            case IDLE -> "Waiting for activity";
        };
    }

    public enum PlayerActivity {
        IDLE,
        MINING,
        FARMING,
        COMBAT,
        WOODCUTTING,
        EXPLORING,
        BUILDING
    }
}
