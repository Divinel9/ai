package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityRoutinePlanner {
    static final int MAX_ROUTINES = 10;

    String morningRoutine(boolean hasFood, boolean toolsReady) {
        return "utility:morning:food=" + hasFood + ":tools=" + toolsReady;
    }

    String morningRoutine(boolean hasFood, boolean toolsReady, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:morning:food=" + hasFood
            + ":tools=" + toolsReady
            + ":mode=" + morningMode(hasFood, toolsReady, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String eveningRoutine(boolean organized, boolean bedReady) {
        return "utility:evening:organized=" + organized + ":bed=" + bedReady;
    }

    String eveningRoutine(boolean organized, boolean bedReady, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:evening:organized=" + organized
            + ":bed=" + bedReady
            + ":mode=" + eveningMode(organized, bedReady, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String inventoryRoutine(int junkCount) {
        return "utility:inventory_routine:junk=" + Math.max(0, junkCount);
    }

    String inventoryRoutine(int junkCount, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:inventory_routine:junk=" + Math.max(0, junkCount)
            + ":mode=" + inventoryMode(junkCount, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String equipmentRoutine(boolean repairNeeded) {
        return "utility:equipment_routine:repair=" + repairNeeded;
    }

    String equipmentRoutine(boolean repairNeeded, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:equipment_routine:repair=" + repairNeeded
            + ":mode=" + equipmentMode(repairNeeded, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String basePatrolRoutine(int poiCount) {
        return "utility:base_patrol:pois=" + Math.max(0, poiCount);
    }

    String basePatrolRoutine(int poiCount, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:base_patrol:pois=" + Math.max(0, poiCount)
            + ":mode=" + patrolMode(poiCount, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String resourceRoutine(int fuelCount, int foodCount) {
        return "utility:resource_routine:fuel=" + Math.max(0, fuelCount) + ":food=" + Math.max(0, foodCount);
    }

    String resourceRoutine(int fuelCount, int foodCount, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:resource_routine:fuel=" + Math.max(0, fuelCount)
            + ":food=" + Math.max(0, foodCount)
            + ":focus=" + resourceFocus(fuelCount, foodCount, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String buildingRoutine(int workstationCount) {
        return "utility:building_routine:workstations=" + Math.max(0, workstationCount);
    }

    String buildingRoutine(int workstationCount, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:building_routine:workstations=" + Math.max(0, workstationCount)
            + ":mode=" + buildingMode(workstationCount, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String farmRoutine(int cropStock) {
        return "utility:farm_routine:stock=" + Math.max(0, cropStock);
    }

    String farmRoutine(int cropStock, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:farm_routine:stock=" + Math.max(0, cropStock)
            + ":mode=" + stockMode(cropStock, normalizedContext, "reseed")
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String animalRoutine(int productStock) {
        return "utility:animal_routine:products=" + Math.max(0, productStock);
    }

    String animalRoutine(int productStock, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:animal_routine:products=" + Math.max(0, productStock)
            + ":mode=" + stockMode(productStock, normalizedContext, "restock")
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    String dailyReportRoutine(int tasks) {
        return "utility:daily_report:tasks=" + Math.max(0, tasks);
    }

    String dailyReportRoutine(int tasks, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:daily_report:tasks=" + Math.max(0, tasks)
            + ":mode=" + reportMode(tasks, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":context=" + contextTag(normalizedContext);
    }

    private String morningMode(boolean hasFood, boolean toolsReady, String context) {
        if (containsAny(context, "unsafe", "critical", "danger")) {
            return "recover";
        }
        if (!hasFood || !toolsReady) {
            return "prepare";
        }
        return "ready";
    }

    private String eveningMode(boolean organized, boolean bedReady, String context) {
        if (containsAny(context, "unsafe", "no_target", "missing")) {
            return "search";
        }
        if (containsAny(context, "night", "phantom", "sleep") || !bedReady) {
            return "sleep_ready";
        }
        return organized ? "secure" : "reset";
    }

    private String inventoryMode(int junkCount, String context) {
        if (containsAny(context, "fuel", "low_supply", "empty")) {
            return "refill";
        }
        if (junkCount > 4) {
            return "sort";
        }
        return "steady";
    }

    private String equipmentMode(boolean repairNeeded, String context) {
        if (containsAny(context, "unsafe", "failure", "failed", "error")) {
            return "recover";
        }
        return repairNeeded ? "repair" : "ready";
    }

    private String patrolMode(int poiCount, String context) {
        if (containsAny(context, "bell", "raid", "pillager", "alarm")) {
            return "alarm";
        }
        return poiCount <= 0 ? "register" : "patrol";
    }

    private String resourceFocus(int fuelCount, int foodCount, String context) {
        if (containsAny(context, "fuel", "furnace", "smelt", "low_supply")) {
            return "fuel";
        }
        if (containsAny(context, "food", "hunger", "starve") || foodCount <= 0) {
            return "food";
        }
        return fuelCount <= 0 ? "fuel" : "balanced";
    }

    private String buildingMode(int workstationCount, String context) {
        if (containsAny(context, "redstone", "lever", "button", "state_invalid")) {
            return "repair";
        }
        return workstationCount <= 0 ? "expand" : "maintain";
    }

    private String stockMode(int stock, String context, String emptyMode) {
        if (containsAny(context, "missing", "empty", "low")) {
            return emptyMode;
        }
        return stock <= 0 ? emptyMode : "steady";
    }

    private String reportMode(int tasks, String context) {
        if (containsAny(context, "error", "failure", "failed", "invalid")) {
            return "incident";
        }
        return tasks > MAX_ROUTINES ? "compressed" : "steady";
    }

    private String contextTag(String context) {
        if (context == null || context.isBlank() || "utility".equals(context)) {
            return "steady";
        }
        if (containsAny(context, "unsafe", "critical", "danger")) {
            return "danger";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "fuel";
        }
        if (containsAny(context, "night", "sleep", "phantom", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "redstone", "lever", "button", "bell", "jukebox")) {
            return "interaction";
        }
        return "mixed";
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
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}
