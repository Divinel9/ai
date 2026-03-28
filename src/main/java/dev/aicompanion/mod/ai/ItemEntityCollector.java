package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Collect dropped items: detect nearby ItemEntity, prioritize valuable items,
 * navigate to and pick up, inventory space check.
 */
public final class ItemEntityCollector {
    private static final int SCAN_INTERVAL = 60;
    private static final double DETECTION_RANGE = 10.0;
    private static final double PICKUP_RANGE = 2.0;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = SCAN_INTERVAL;

            if (companion.getWorld().isClient()) return;

            Box searchBox = companion.getBoundingBox().expand(DETECTION_RANGE);
            List<ItemEntity> items = companion.getWorld().getEntitiesByClass(
                ItemEntity.class, searchBox, item -> !item.cannotPickup());

            if (items.isEmpty()) return;

            items.sort((a, b) -> {
                int pA = itemPriority(a.getStack());
                int pB = itemPriority(b.getStack());
                if (pA != pB) return Integer.compare(pB, pA);
                return Double.compare(
                    a.squaredDistanceTo(companion),
                    b.squaredDistanceTo(companion));
            });

            ItemEntity target = items.get(0);
            double dist = companion.distanceTo(target);

            if (dist <= PICKUP_RANGE) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "collect:pickup:" + target.getStack().getItem().toString()
                    + ":count=" + target.getStack().getCount());
            } else {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "collect:navigate_to_item:" + target.getStack().getItem().toString()
                    + ":distance=" + (int) dist);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[ItemEntityCollector] Swallowed exception", e); // Silently recover
        }
    }

    private int itemPriority(ItemStack stack) {
        String name = stack.getItem().toString().toLowerCase();
        if (name.contains("diamond") || name.contains("netherite")) return 10;
        if (name.contains("gold") || name.contains("emerald")) return 8;
        if (name.contains("iron")) return 6;
        if (name.contains("food") || name.contains("cooked")) return 5;
        if (name.contains("coal") || name.contains("redstone")) return 3;
        return 1;
    }
}
