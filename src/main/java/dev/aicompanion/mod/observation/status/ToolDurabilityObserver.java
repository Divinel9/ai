package dev.aicompanion.mod.observation.status;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class ToolDurabilityObserver {
    public static final int DURABILITY_WARNING_PERCENT = 15;
    private static final int CRITICAL_DURABILITY_PERCENT = 5;

    public List<ToolStatus> observeTools(CompanionEntity companion) {
        if (companion == null) {
            return List.of();
        }
        List<ToolStatus> tools = new ArrayList<>();
        createStatus(companion.getMainHandStack()).ifPresent(tools::add);
        createStatus(companion.getOffHandStack()).ifPresent(tools::add);
        return List.copyOf(tools);
    }

    static java.util.Optional<ToolStatus> createStatus(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageable()) {
            return java.util.Optional.empty();
        }
        int maxDamage = Math.max(1, stack.getMaxDamage());
        int remaining = Math.max(0, maxDamage - stack.getDamage());
        int remainingPercent = Math.max(0, Math.min(100, (remaining * 100) / maxDamage));
        return java.util.Optional.of(new ToolStatus(
            Registries.ITEM.getId(stack.getItem()).getPath(),
            remainingPercent,
            remainingPercent <= DURABILITY_WARNING_PERCENT,
            classifySeverity(remainingPercent),
            remaining
        ));
    }

    public String summarize(List<ToolStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return "observation:tool_durability:none";
        }
        long warnings = statuses.stream().filter(ToolStatus::warning).count();
        long critical = statuses.stream().filter(status -> "critical".equals(status.severity())).count();
        return "observation:tool_durability:tracked=" + statuses.size()
            + ":warning=" + warnings
            + ":critical=" + critical;
    }

    static String classifySeverity(int remainingPercent) {
        int safePercent = Math.max(0, Math.min(100, remainingPercent));
        if (safePercent <= CRITICAL_DURABILITY_PERCENT) {
            return "critical";
        }
        if (safePercent <= DURABILITY_WARNING_PERCENT) {
            return "warning";
        }
        return "stable";
    }

    public record ToolStatus(String itemId, int remainingPercent, boolean warning, String severity, int remainingDurability) {
        public ToolStatus {
            itemId = itemId == null || itemId.isBlank() ? "unknown_tool" : itemId;
            remainingPercent = Math.max(0, Math.min(100, remainingPercent));
            severity = severity == null || severity.isBlank() ? "stable" : severity;
            remainingDurability = Math.max(0, remainingDurability);
        }
    }
}
