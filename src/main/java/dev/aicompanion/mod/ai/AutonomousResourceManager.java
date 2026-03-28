package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Resource planning for autonomous behavior.
 * Tracks resource needs for current goals, plans gathering routes, and prioritizes scarce resources.
 */
public final class AutonomousResourceManager {
    private static final int MAX_RESOURCE_NEEDS = 32;
    private static final long CHECK_INTERVAL_TICKS = 200L;

    private final Map<String, ResourceNeed> resourceNeeds = new LinkedHashMap<>();
    private long lastCheckTick;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            updateInventoryCounts(companion);
            return resourceNeeds.size();
        } catch (Exception e) {
            return -99;
        }
    }

    public int registerNeed(String resourceName, int requiredAmount, double priority) {
        try {
            if (resourceName == null || resourceName.isBlank()) return -1;
            if (resourceNeeds.size() >= MAX_RESOURCE_NEEDS && !resourceNeeds.containsKey(resourceName)) {
                return -2;
            }
            resourceNeeds.put(resourceName, new ResourceNeed(resourceName, requiredAmount, 0, priority));
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public int removeNeed(String resourceName) {
        try {
            return resourceNeeds.remove(resourceName) != null ? 0 : -1;
        } catch (Exception e) {
            return -99;
        }
    }

    public Optional<ResourceNeed> getMostUrgentNeed() {
        try {
            return resourceNeeds.values().stream()
                .filter(n -> n.currentAmount < n.requiredAmount)
                .max(Comparator.comparingDouble(n -> n.priority * (1.0D - n.getFulfillmentRatio())));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<ResourceNeed> getUnfulfilledNeeds() {
        try {
            List<ResourceNeed> unfulfilled = new ArrayList<>();
            for (ResourceNeed need : resourceNeeds.values()) {
                if (need.currentAmount < need.requiredAmount) {
                    unfulfilled.add(need);
                }
            }
            unfulfilled.sort(Comparator.comparingDouble(
                (ResourceNeed n) -> n.priority * (1.0D - n.getFulfillmentRatio())).reversed());
            return unfulfilled;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public Map<String, ResourceNeed> getAllNeeds() {
        return Collections.unmodifiableMap(resourceNeeds);
    }

    private void updateInventoryCounts(CompanionEntity companion) {
        try {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
                ItemStack stack = companion.getCompanionInventory().getStack(i);
                if (stack.isEmpty()) continue;
                String name = stack.getItem().toString();
                counts.merge(name, stack.getCount(), Integer::sum);
            }
            for (ResourceNeed need : resourceNeeds.values()) {
                need.currentAmount = counts.getOrDefault(need.resourceName, 0);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousResourceManager] Swallowed exception", ignored);
        }
    }

    public static final class ResourceNeed {
        final String resourceName;
        final int requiredAmount;
        int currentAmount;
        final double priority;

        ResourceNeed(String resourceName, int requiredAmount, int currentAmount, double priority) {
            this.resourceName = resourceName;
            this.requiredAmount = requiredAmount;
            this.currentAmount = currentAmount;
            this.priority = priority;
        }

        public String getResourceName() { return resourceName; }
        public int getRequiredAmount() { return requiredAmount; }
        public int getCurrentAmount() { return currentAmount; }
        public double getPriority() { return priority; }
        public int getDeficit() { return Math.max(0, requiredAmount - currentAmount); }

        public double getFulfillmentRatio() {
            return requiredAmount > 0 ? (double) currentAmount / requiredAmount : 1.0D;
        }
    }
}
