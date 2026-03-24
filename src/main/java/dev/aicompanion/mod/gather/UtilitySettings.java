package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class UtilitySettings {
    static final int DEFAULT_AUTO_ORGANIZE_INTERVAL = 6000;
    static final int DEFAULT_MIN_FOOD_RESERVE = 10;
    static final boolean AUTO_EAT_DEFAULT = true;
    static final boolean AUTO_SLEEP_DEFAULT = true;
    static final boolean GLOBAL_AUTO_ENABLED = true;
    static final int SYSTEM_SETTINGS_COUNT = 4;

    private boolean alertsEnabled = true;
    private boolean returnEnabled = true;
    private boolean autoOrganizeEnabled = true;
    private boolean autoEatEnabled = AUTO_EAT_DEFAULT;
    private boolean autoSleepEnabled = AUTO_SLEEP_DEFAULT;
    private boolean globalAutomationEnabled = GLOBAL_AUTO_ENABLED;
    private final Map<String, Boolean> systemEnabled = new LinkedHashMap<>();

    UtilitySettings() {
        this.systemEnabled.put("farming", true);
        this.systemEnabled.put("animal", true);
        this.systemEnabled.put("trade", true);
        this.systemEnabled.put("utility", true);
    }

    int getAutoOrganizeInterval() {
        return DEFAULT_AUTO_ORGANIZE_INTERVAL;
    }

    int getMinFoodReserve() {
        return DEFAULT_MIN_FOOD_RESERVE;
    }

    void setAutoOrganize(boolean enabled) {
        this.autoOrganizeEnabled = enabled;
    }

    void setAutoEat(boolean enabled) {
        this.autoEatEnabled = enabled;
    }

    void setAutoSleep(boolean enabled) {
        this.autoSleepEnabled = enabled;
    }

    String emitCode(boolean autoOrganize, int foodReserve) {
        return "utility:settings:auto_organize=" + autoOrganize + ":food_reserve=" + Math.max(0, foodReserve);
    }

    String emitCode() {
        return "utility:settings:alerts=" + this.alertsEnabled + ":return=" + this.returnEnabled;
    }

    void setGlobalAutomationEnabled(boolean enabled) {
        this.globalAutomationEnabled = enabled;
    }

    void setSystemEnabled(String system, boolean enabled) {
        if (system == null || system.isBlank()) {
            return;
        }
        this.systemEnabled.put(system.toLowerCase(java.util.Locale.ROOT), enabled);
    }

    boolean isSystemEnabled(String system) {
        if (!this.globalAutomationEnabled) {
            return false;
        }
        if (system == null || system.isBlank()) {
            return true;
        }
        return this.systemEnabled.getOrDefault(system.toLowerCase(java.util.Locale.ROOT), true);
    }

    String emitUnifiedCode(String farmingMode, boolean animalAlerts, TradeSettings.Settings tradeSettings) {
        return emitUnifiedCode(farmingMode, animalAlerts, tradeSettings, "utility", "");
    }

    String emitUnifiedCode(String farmingMode, boolean animalAlerts, TradeSettings.Settings tradeSettings, String currentAction, String currentContext) {
        TradeSettings.Settings normalizedTrade = tradeSettings == null ? new TradeSettings.Settings("balanced", false, false) : tradeSettings;
        String normalizedAction = currentAction == null || currentAction.isBlank() ? "utility" : currentAction.toLowerCase(java.util.Locale.ROOT);
        String activeSystem = resolveActiveSystem(normalizedAction);
        String mode = actionMode(normalizedAction, currentContext);
        return "utility:settings:global="
            + this.globalAutomationEnabled
            + ":systems="
            + this.systemEnabled.size()
            + ":active_system="
            + activeSystem
            + ":enabled="
            + isSystemEnabled(activeSystem)
            + ":mode="
            + mode
            + ":farming="
            + (farmingMode == null || farmingMode.isBlank() ? "manual" : farmingMode)
            + ":animal_alerts="
            + animalAlerts
            + ":trade_mode="
            + normalizedTrade.mode()
            + ":organize="
            + this.autoOrganizeEnabled
            + ":eat="
            + this.autoEatEnabled
            + ":sleep="
            + this.autoSleepEnabled;
    }

    private String resolveActiveSystem(String currentAction) {
        if (currentAction == null || currentAction.isBlank()) {
            return "utility";
        }
        if (currentAction.contains("trade")) {
            return "trade";
        }
        if (currentAction.contains("farm") || currentAction.contains("crop") || currentAction.contains("harvest")) {
            return "farming";
        }
        if (currentAction.contains("animal") || currentAction.contains("breed") || currentAction.contains("feed")) {
            return "animal";
        }
        return "utility";
    }

    private String actionMode(String currentAction, String currentContext) {
        String normalizedAction = currentAction == null ? "" : currentAction;
        String normalizedContext = currentContext == null ? "" : currentContext.toLowerCase(java.util.Locale.ROOT);
        if ("use_bed".equals(normalizedAction)) {
            return this.autoSleepEnabled ? "sleep_auto" : "sleep_manual";
        }
        if ("fuel_furnace".equals(normalizedAction) || normalizedAction.contains("smelt")) {
            return this.autoOrganizeEnabled ? "supply_auto" : "supply_manual";
        }
        if (normalizedContext.contains("unsafe") || normalizedContext.contains("failure")) {
            return this.alertsEnabled ? "alert_watch" : "alert_muted";
        }
        return this.globalAutomationEnabled ? "auto" : "manual";
    }

    Map<String, Boolean> snapshot() {
        return Map.copyOf(this.systemEnabled);
    }
}
