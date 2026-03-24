package dev.aicompanion.mod.memory;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import dev.aicompanion.mod.AiCompanionMod;

public final class InventoryDeltaAnalyzer {
    public static final String DELTA_GAINED = "delta.gained";
    public static final String DELTA_LOST = "delta.lost";
    public static final int SIGNIFICANT_DELTA_THRESHOLD = 10;
    private static final java.util.Set<String> IMPORTANT_ITEMS = java.util.Set.of("diamond", "netherite_ingot", "elytra");

    private InventoryDeltaAnalyzer() {}

    public static String summarizeInventory(Inventory inventory) {
        if (inventory == null) {
            return "empty";
        }
        Map<String, Integer> counts = new HashMap<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
            counts.merge(itemId, stack.getCount(), Integer::sum);
        }
        if (counts.isEmpty()) {
            return "empty";
        }
        StringJoiner joiner = new StringJoiner(", ");
        counts.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> joiner.add(entry.getValue() + "x" + entry.getKey()));
        return joiner.toString();
    }

    public static InventoryDelta compare(String beforeSummary, String afterSummary, String target) {
        Map<String, Integer> before = parseSummary(beforeSummary);
        Map<String, Integer> after = parseSummary(afterSummary);
        Map<String, Integer> deltaByItem = new HashMap<>();
        before.forEach((item, count) -> deltaByItem.put(item, -count));
        after.forEach((item, count) -> deltaByItem.merge(item, count, Integer::sum));

        int totalGain = 0;
        int totalLoss = 0;
        int targetDelta = 0;
        String largestGainItem = "";
        int largestGain = 0;
        String largestLossItem = "";
        int largestLoss = 0;
        for (Map.Entry<String, Integer> entry : deltaByItem.entrySet()) {
            int delta = entry.getValue();
            if (delta > 0) {
                totalGain += delta;
                if (delta > largestGain) {
                    largestGain = delta;
                    largestGainItem = entry.getKey();
                }
            } else if (delta < 0) {
                totalLoss += -delta;
                if (-delta > largestLoss) {
                    largestLoss = -delta;
                    largestLossItem = entry.getKey();
                }
            }
            if (matchesTarget(entry.getKey(), target)) {
                targetDelta += delta;
            }
        }
        return new InventoryDelta(
            Map.copyOf(deltaByItem),
            totalGain,
            totalLoss,
            targetDelta,
            largestGainItem,
            largestGain,
            largestLossItem,
            largestLoss
        );
    }

    public static String detectItemLoss(Map<String, Integer> before, Map<String, Integer> after) {
        if (before == null || before.isEmpty()) {
            return "";
        }
        Map<String, Integer> safeAfter = after == null ? Map.of() : after;
        for (String itemId : IMPORTANT_ITEMS) {
            int beforeCount = Math.max(0, before.getOrDefault(itemId, 0));
            int afterCount = Math.max(0, safeAfter.getOrDefault(itemId, 0));
            if (beforeCount > afterCount) {
                return "inventory:lost:" + itemId + ":" + (beforeCount - afterCount);
            }
        }
        return "";
    }

    public static String detectItemLoss(String beforeSummary, String afterSummary) {
        return detectItemLoss(parseSummary(beforeSummary), parseSummary(afterSummary));
    }

    public static Map<String, Integer> analyzeDelta(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> safeBefore = before == null ? Map.of() : before;
        Map<String, Integer> safeAfter = after == null ? Map.of() : after;
        Map<String, Integer> normalized = new HashMap<>();
        safeBefore.forEach((item, count) -> normalized.put(normalize(item), -Math.max(0, count)));
        safeAfter.forEach((item, count) -> normalized.merge(normalize(item), Math.max(0, count), Integer::sum));

        Map<String, Integer> analyzed = new java.util.LinkedHashMap<>();
        normalized.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> {
                if (entry.getValue() > 0) {
                    analyzed.put(DELTA_GAINED + ":" + entry.getKey(), entry.getValue());
                } else if (entry.getValue() < 0) {
                    analyzed.put(DELTA_LOST + ":" + entry.getKey(), -entry.getValue());
                }
            });
        return Map.copyOf(analyzed);
    }

    public static void recordSignificantDelta(Map<String, Integer> delta, MemorySystem memory) {
        if (delta == null || delta.isEmpty() || memory == null) {
            return;
        }
        long gameTime = memory.snapshot().stream().mapToLong(MemoryEvent::gameTime).max().orElse(0L);
        delta.entrySet().stream()
            .filter(entry -> entry.getValue() >= SIGNIFICANT_DELTA_THRESHOLD)
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> memory.record(
                MemoryEventType.OBSERVATION,
                "inventory:" + entry.getKey() + ":" + entry.getValue(),
                2,
                gameTime,
                null
            ));
    }

    static Map<String, Integer> parseSummary(String summary) {
        Map<String, Integer> counts = new HashMap<>();
        if (summary == null || summary.isBlank() || summary.equals("empty")) {
            return counts;
        }
        String[] parts = summary.split(",\\s*");
        for (String part : parts) {
            String trimmed = part.trim();
            int marker = trimmed.indexOf('x');
            if (marker <= 0 || marker >= trimmed.length() - 1) {
                continue;
            }
            try {
                int count = Integer.parseInt(trimmed.substring(0, marker).trim());
                String item = trimmed.substring(marker + 1).trim().toLowerCase(Locale.ROOT);
                if (!item.isBlank() && count != 0) {
                    counts.merge(item, count, Integer::sum);
                }
            } catch (NumberFormatException exception) {
                AiCompanionMod.LOGGER.trace("Failed to parse count from inventory summary token: {}", trimmed, exception);
            }
        }
        return counts;
    }

    private static boolean matchesTarget(String itemId, String target) {
        String normalizedItem = normalize(itemId);
        String normalizedTarget = normalize(target);
        if (normalizedTarget.isBlank()) {
            return false;
        }
        if (normalizedItem.contains(normalizedTarget)) {
            return true;
        }
        return switch (normalizedTarget) {
            case "wood" -> normalizedItem.contains("log") || normalizedItem.contains("wood") || normalizedItem.contains("stem") || normalizedItem.contains("hyphae");
            case "stone" -> normalizedItem.contains("stone") || normalizedItem.contains("cobblestone") || normalizedItem.contains("deepslate");
            case "ore" -> normalizedItem.contains("ore") || normalizedItem.contains("raw_iron") || normalizedItem.contains("raw_gold") || normalizedItem.contains("diamond");
            case "food" -> normalizedItem.contains("bread") || normalizedItem.contains("beef") || normalizedItem.contains("pork") || normalizedItem.contains("chicken")
                || normalizedItem.contains("mutton") || normalizedItem.contains("rabbit") || normalizedItem.contains("potato") || normalizedItem.contains("carrot")
                || normalizedItem.contains("apple");
            case "seed" -> normalizedItem.contains("seed");
            default -> false;
        };
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT)
            .replace("minecraft:", "")
            .replaceAll("[^a-z0-9_ ]", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }

    public record InventoryDelta(
        Map<String, Integer> deltaByItem,
        int totalGain,
        int totalLoss,
        int targetDelta,
        String largestGainItem,
        int largestGain,
        String largestLossItem,
        int largestLoss
    ) {
        public int netChange() {
            return this.totalGain - this.totalLoss;
        }

        public String summary() {
            StringBuilder builder = new StringBuilder();
            builder.append("net=").append(netChange());
            builder.append(", gain=").append(this.totalGain);
            builder.append(", loss=").append(this.totalLoss);
            builder.append(", target=").append(this.targetDelta);
            if (!this.largestGainItem.isBlank() && this.largestGain > 0) {
                builder.append(", top_gain=").append(this.largestGain).append("x").append(this.largestGainItem);
            }
            if (!this.largestLossItem.isBlank() && this.largestLoss > 0) {
                builder.append(", top_loss=").append(this.largestLoss).append("x").append(this.largestLossItem);
            }
            return builder.toString();
        }
    }
}
