package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityDispenserController {
    static final int DISPENSER_SLOTS = 9;
    static final int MIN_AMMO_RESERVE = 16;

    boolean shouldDispense(int itemCount, String itemType) {
        return Math.max(0, itemCount) > 0 && !"idle".equals(normalize(itemType));
    }

    int getDispenseInterval(String itemType) {
        String normalized = normalize(itemType);
        if (normalized.contains("arrow")) {
            return 10;
        }
        if (normalized.contains("water") || normalized.contains("lava")) {
            return 40;
        }
        return 20;
    }

    boolean isEmpty(int itemCount) {
        return Math.max(0, itemCount) <= 0;
    }

    boolean needsRefill(String itemType, int itemCount) {
        String normalized = normalize(itemType);
        if (normalized.contains("arrow") || normalized.contains("snowball") || normalized.contains("fire_charge")) {
            return Math.max(0, itemCount) < MIN_AMMO_RESERVE;
        }
        return isEmpty(itemCount);
    }

    String planDispenserUsage(BlockPos dispenserPos, String loadItemType) {
        BlockPos pos = dispenserPos == null ? BlockPos.ORIGIN : dispenserPos;
        return "utility:dispenser_plan:pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ":item=" + normalize(loadItemType) + ":slots=" + DISPENSER_SLOTS;
    }

    String emitCode(String mode, int loaded) {
        return "utility:dispenser:mode="
            + normalize(mode)
            + ":loaded="
            + Math.max(0, loaded);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "idle" : value.toLowerCase(Locale.ROOT);
    }
}
