package dev.aicompanion.mod.observation.status;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;

public final class EnchantmentDetector {
    public static final int MAX_ENCHANTMENT_SCAN_SLOTS = 41;
    private static final int RARE_ENCHANT_LEVEL = 4;

    public List<EnchantmentInfo> detectEnchantments(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasEnchantments()) {
            return List.of();
        }
        List<EnchantmentInfo> enchantments = new ArrayList<>();
        var component = EnchantmentHelper.getEnchantments(stack);
        for (var entry : component.getEnchantmentEntries()) {
            var key = entry.getKey().getKey();
            if (key.isEmpty()) continue;
            String id = key.get().getValue().getPath();
            int level = entry.getIntValue();
            String normalizedId = normalize(id);
            enchantments.add(new EnchantmentInfo(
                normalizedId,
                Math.max(1, level),
                classifyCategory(normalizedId),
                isRare(normalizedId, level)
            ));
        }
        return List.copyOf(enchantments);
    }

    public String summarize(List<EnchantmentInfo> enchantments) {
        if (enchantments == null || enchantments.isEmpty()) {
            return "observation:enchantments:none";
        }
        long rare = enchantments.stream().filter(EnchantmentInfo::rare).count();
        return "observation:enchantments:count=" + enchantments.size() + ":rare=" + rare;
    }

    public String classifyCategory(String enchantmentId) {
        String normalized = normalize(enchantmentId);
        if (normalized.contains("protection") || normalized.contains("thorns") || normalized.contains("feather_falling")) {
            return "defense";
        }
        if (normalized.contains("sharpness") || normalized.contains("smite") || normalized.contains("power")) {
            return "combat";
        }
        if (normalized.contains("efficiency") || normalized.contains("fortune") || normalized.contains("silk_touch")) {
            return "utility";
        }
        return "general";
    }

    public boolean isRare(String enchantmentId, int level) {
        String normalized = normalize(enchantmentId);
        return Math.max(1, level) >= RARE_ENCHANT_LEVEL
            || "mending".equals(normalized)
            || "silk_touch".equals(normalized);
    }

    private static String normalize(String enchantmentId) {
        if (enchantmentId == null || enchantmentId.isBlank()) {
            return "unknown_enchantment";
        }
        return enchantmentId.replace("minecraft:", "");
    }

    public record EnchantmentInfo(String enchantmentId, int level, String category, boolean rare) {
        public EnchantmentInfo(String enchantmentId, int level) {
            this(enchantmentId, level, "general", false);
        }

        public EnchantmentInfo {
            enchantmentId = normalize(enchantmentId);
            level = Math.max(1, level);
            category = category == null || category.isBlank() ? "general" : category;
        }
    }
}
