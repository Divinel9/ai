package dev.aicompanion.mod.observation.status;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class ArmorDamageMonitor {
    public static final int ARMOR_CRITICAL_PERCENT = 10;

    public ArmorReport monitorArmor(CompanionEntity companion) {
        if (companion == null) {
            return new ArmorReport(List.of(), 0, false);
        }
        List<ArmorPieceStatus> pieces = new ArrayList<>();
        for (ItemStack stack : companion.getArmorItems()) {
            createStatus(stack).ifPresent(pieces::add);
        }
        return monitorArmor(pieces);
    }

    static ArmorReport monitorArmor(List<ArmorPieceStatus> pieces) {
        if (pieces == null || pieces.isEmpty()) {
            return new ArmorReport(List.of(), 0, false);
        }
        int armorScore = pieces.stream().mapToInt(ArmorPieceStatus::protection).sum();
        boolean critical = pieces.stream().anyMatch(ArmorPieceStatus::critical);
        return new ArmorReport(List.copyOf(pieces), armorScore, critical);
    }

    private static java.util.Optional<ArmorPieceStatus> createStatus(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armorItem) || !stack.isDamageable()) {
            return java.util.Optional.empty();
        }
        int maxDamage = Math.max(1, stack.getMaxDamage());
        int remaining = Math.max(0, maxDamage - stack.getDamage());
        int remainingPercent = Math.max(0, Math.min(100, (remaining * 100) / maxDamage));
        return java.util.Optional.of(new ArmorPieceStatus(
            Registries.ITEM.getId(stack.getItem()).getPath(),
            0,
            remainingPercent,
            remainingPercent <= ARMOR_CRITICAL_PERCENT
        ));
    }

    public record ArmorReport(List<ArmorPieceStatus> pieces, int armorScore, boolean critical) {
        public ArmorReport {
            pieces = pieces == null ? List.of() : List.copyOf(pieces);
            armorScore = Math.max(0, armorScore);
        }
    }

    public record ArmorPieceStatus(String itemId, int protection, int remainingPercent, boolean critical) {
        public ArmorPieceStatus {
            itemId = itemId == null || itemId.isBlank() ? "unknown_armor" : itemId;
            protection = Math.max(0, protection);
            remainingPercent = Math.max(0, Math.min(100, remainingPercent));
        }
    }
}
