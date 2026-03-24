package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilitySurvivalPreparationSelector {
    private static final UtilitySurvivalRaidDefense RAID_DEFENSE = new UtilitySurvivalRaidDefense();
    private static final UtilitySurvivalNetherKit NETHER_KIT = new UtilitySurvivalNetherKit();
    private static final UtilitySurvivalFireResistance FIRE_RESISTANCE = new UtilitySurvivalFireResistance();
    private static final UtilitySurvivalPiglinManagement PIGLIN_MANAGEMENT = new UtilitySurvivalPiglinManagement();
    private static final UtilitySurvivalEndPrep END_PREP = new UtilitySurvivalEndPrep();
    private static final UtilitySurvivalTotemPriority TOTEM_PRIORITY = new UtilitySurvivalTotemPriority();
    private static final UtilitySurvivalGoldenApple GOLDEN_APPLE = new UtilitySurvivalGoldenApple();

    private UtilitySurvivalPreparationSelector() {
    }

    static String selectPreparationStatus(String dimensionId, Map<String, Integer> inventory, double health, int hostileCount) {
        String safeDimensionId = dimensionId == null || dimensionId.isBlank() ? "overworld" : dimensionId;
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        boolean inCombat = hostileCount > 0;
        return switch (safeDimensionId) {
            case "the_nether" -> firstNonBlank(
                NETHER_KIT.prepareNetherKit(safeInventory),
                FIRE_RESISTANCE.prioritizeFireResistance("the_nether", Map.of("fire_resistance", safeInventory.getOrDefault("fire_resistance_potion", 0))),
                PIGLIN_MANAGEMENT.managePiglin(safeInventory.getOrDefault("golden_boots", 0) > 0, false)
            );
            case "the_end" -> firstNonBlank(
                END_PREP.prepareEndExpedition(safeInventory),
                TOTEM_PRIORITY.emitCode(TOTEM_PRIORITY.shouldEquipTotem(health, inCombat, true), true),
                GOLDEN_APPLE.checkGoldenAppleReserve(safeInventory)
            );
            default -> firstNonBlank(
                GOLDEN_APPLE.checkGoldenAppleReserve(safeInventory),
                TOTEM_PRIORITY.emitCode(TOTEM_PRIORITY.shouldEquipTotem(health, inCombat, false), false)
            );
        };
    }

    static String selectPreparationStatus(String dimensionId, Map<String, Integer> inventory, double health, int hostileCount, String context, int failureCount) {
        String safeDimensionId = dimensionId == null || dimensionId.isBlank() ? "overworld" : dimensionId;
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        boolean inCombat = hostileCount > 0;
        return switch (safeDimensionId) {
            case "the_nether" -> firstNonBlank(
                NETHER_KIT.prepareNetherKit(safeInventory, context, failureCount),
                FIRE_RESISTANCE.prioritizeFireResistance(
                    "the_nether",
                    Map.of("fire_resistance", safeInventory.getOrDefault("fire_resistance_potion", 0)),
                    context,
                    failureCount
                ),
                PIGLIN_MANAGEMENT.managePiglin(safeInventory.getOrDefault("golden_boots", 0) > 0, false, context, failureCount)
            );
            case "the_end" -> firstNonBlank(
                END_PREP.prepareEndExpedition(safeInventory, context, failureCount),
                TOTEM_PRIORITY.emitCode(TOTEM_PRIORITY.shouldEquipTotem(health, inCombat, true), true, context, failureCount),
                GOLDEN_APPLE.checkGoldenAppleReserve(safeInventory, context, failureCount)
            );
            default -> firstNonBlank(
                hostileCount >= 2 ? RAID_DEFENSE.planRaidDefense(net.minecraft.util.math.BlockPos.ORIGIN, hostileCount, context, failureCount) : "",
                GOLDEN_APPLE.checkGoldenAppleReserve(safeInventory, context, failureCount),
                TOTEM_PRIORITY.emitCode(TOTEM_PRIORITY.shouldEquipTotem(health, inCombat, false), false, context, failureCount)
            );
        };
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
