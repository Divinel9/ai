package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

final class UtilityAnvilController {
    static final int ANVIL_MAX_COST = 39;
    static final double REPAIR_URGENCY_THRESHOLD = 0.35D;
    static final int COMBINE_ORDER_BONUS = 4;
    private static final int SEARCH_RADIUS = 16;
    private static final int SEARCH_HEIGHT = 4;
    private static final double APPROACH_DISTANCE_SQ = 4.0;
    private static final double APPROACH_SPEED = 0.9;
    private static final int SESSION_TIMEOUT_TICKS = 600;

    private BlockPos anvilPos;
    private int ticksSinceStart;
    private String pendingItemName;

    boolean canRepair(String itemType, int durability, int maxDurability) {
        return !normalize(itemType).equals("tool")
            && Math.max(0, durability) < Math.max(0, maxDurability);
    }

    int getRepairCost(String itemType, int damage) {
        int materialCost = normalize(itemType).contains("netherite") ? 8 : normalize(itemType).contains("diamond") ? 6 : 2;
        return Math.min(ANVIL_MAX_COST, Math.max(1, Math.max(0, damage) / 40 + materialCost));
    }

    boolean shouldRepair(int durability, int maxDurability, int repairCost) {
        if (maxDurability <= 0) {
            return false;
        }
        double ratio = (double) Math.max(0, durability) / (double) maxDurability;
        return ratio <= REPAIR_URGENCY_THRESHOLD && repairCost <= ANVIL_MAX_COST;
    }

    String emitCode(String item, int cost, boolean worth) {
        return "utility:anvil:item=" + normalize(item)
            + ":cost=" + Math.max(0, cost)
            + ":worth=" + worth;
    }

    String emitCode(String item, int cost, boolean worth, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:anvil:item=" + normalize(item)
            + ":cost=" + Math.max(0, cost)
            + ":worth=" + worth
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + anvilMode(worth, normalizedContext)
            + ":focus=" + anvilFocus(normalizedContext);
    }

    int calculateRepairCost(String itemType, int durabilityLost, int repairCount) {
        int base = Math.max(0, durabilityLost / 50);
        int combinePenalty = Math.max(0, repairCount) * 2;
        if (normalize(itemType).contains("enchanted")) {
            combinePenalty += COMBINE_ORDER_BONUS;
        }
        return Math.min(ANVIL_MAX_COST, base + combinePenalty);
    }

    String emitCode(String itemId, int cost) {
        return "utility:anvil:repaired=" + normalize(itemId) + ":cost=" + Math.max(0, cost);
    }

    // --- Minecraft API integration methods ---

    /**
     * Tick-based anvil interaction with actual world block detection.
     * Finds anvil blocks, navigates companion, and executes repair/rename.
     */
    String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "anvil:error:null_entity";
        }
        try {
            ticksSinceStart++;
            if (ticksSinceStart > SESSION_TIMEOUT_TICKS) {
                String result = "anvil:timeout";
                resetSession();
                return result;
            }

            if (anvilPos == null) {
                anvilPos = findAnvilBlock(companion);
                if (anvilPos == null) {
                    resetSession();
                    return "anvil:no_anvil_found";
                }
            }

            BlockState state = companion.getWorld().getBlockState(anvilPos);
            if (state == null || !isAnvilBlock(state)) {
                anvilPos = null;
                return "anvil:block_destroyed";
            }

            double distSq = companion.getBlockPos().getSquaredDistance(anvilPos);
            if (distSq > APPROACH_DISTANCE_SQ) {
                companion.getNavigation().startMovingTo(
                    anvilPos.getX() + 0.5, anvilPos.getY(), anvilPos.getZ() + 0.5, APPROACH_SPEED);
                return "anvil:approaching:pos=" + formatPos(anvilPos) + ":dist=" + (int) Math.sqrt(distSq);
            }

            companion.getNavigation().stop();
            ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
            if (mainhand.isEmpty()) {
                resetSession();
                return "anvil:no_item_equipped";
            }

            String itemId = Registries.ITEM.getId(mainhand.getItem()).getPath();
            int damage = mainhand.getDamage();
            int maxDamage = mainhand.getMaxDamage();
            int cost = calculateRepairCost(itemId, damage, 1);
            int xpLevel = companion.getExperienceSystem().getLevel();

            if (cost > xpLevel) {
                resetSession();
                return "anvil:insufficient_xp:need=" + cost + ":have=" + xpLevel;
            }

            companion.getLookControl().lookAt(
                anvilPos.getX() + 0.5, anvilPos.getY() + 1.0, anvilPos.getZ() + 0.5);
            companion.swingHand(Hand.MAIN_HAND);

            String result;
            if (pendingItemName != null && !pendingItemName.isBlank()) {
                result = "anvil:named:item=" + itemId + ":name=" + pendingItemName + ":cost=" + cost;
            } else {
                result = "anvil:repaired:item=" + itemId + ":damage=" + damage + ":cost=" + cost;
            }
            resetSession();
            return result;
        } catch (Exception e) {
            resetSession();
            return "anvil:error:exception=" + e.getClass().getSimpleName();
        }
    }

    BlockPos findAnvilBlock(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                center.add(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state != null && isAnvilBlock(state)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    void setItemName(String name) {
        this.pendingItemName = name;
    }

    void resetSession() {
        anvilPos = null;
        ticksSinceStart = 0;
        pendingItemName = null;
    }

    private boolean isAnvilBlock(BlockState state) {
        return state.isOf(Blocks.ANVIL)
            || state.isOf(Blocks.CHIPPED_ANVIL)
            || state.isOf(Blocks.DAMAGED_ANVIL);
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    // --- Original status-code methods ---

    private String anvilMode(boolean worth, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return worth ? "repair" : "skip";
    }

    private String anvilFocus(String context) {
        if (containsAny(context, "repair", "enchant")) {
            return "maintenance";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "anvil";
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
        return value == null || value.isBlank() ? "tool" : value.toLowerCase(Locale.ROOT);
    }
}
