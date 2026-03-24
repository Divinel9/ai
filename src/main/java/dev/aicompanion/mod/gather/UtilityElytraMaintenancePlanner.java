package dev.aicompanion.mod.gather;

final class UtilityElytraMaintenancePlanner {
    static final int ELYTRA_MAX_DURABILITY = 432;

    String checkDurability(int currentDurability) {
        return "utility:elytra:durability=" + Math.max(0, currentDurability) + ":max=" + ELYTRA_MAX_DURABILITY;
    }

    String planRepair(int durabilityLost) {
        return "utility:elytra_repair:lost=" + Math.max(0, durabilityLost) + ":phantom_membranes=" + Math.max(1, durabilityLost / 108);
    }
}
