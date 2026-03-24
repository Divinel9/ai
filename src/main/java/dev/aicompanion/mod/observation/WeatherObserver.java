package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class WeatherObserver {
    private boolean lastRaining;
    private boolean lastThundering;

    public String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
            return "";
        }
        boolean raining = companion.getWorld().isRaining();
        boolean thundering = companion.getWorld().isThundering();
        String response = "";
        if (thundering && !this.lastThundering && isIdle(companion)) {
            queueUtility(companion, "secure_shelter");
            response = ResponseTemplateLoader.get("weather.thunder_warning", "dialogue:weather:thunder_warning");
        } else if (raining && !this.lastRaining && isIdle(companion)) {
            queueUtility(companion, "seek_shelter");
            response = ResponseTemplateLoader.get("weather.rain_shelter", "dialogue:weather:rain_shelter");
        }
        this.lastRaining = raining;
        this.lastThundering = thundering;
        return response;
    }

    private boolean isIdle(CompanionEntity companion) {
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.UTILITY_ASSIST || directive == CompanionDirective.COMBAT_SUPPORT) {
            return false;
        }
        return companion.getTarget() == null && companion.getNavigation().isIdle();
    }

    private void queueUtility(CompanionEntity companion, String action) {
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        if (companion.getBehaviorSettings().getRequestedUtilityAction().isBlank()) {
            companion.getBehaviorSettings().setRequestedUtilityAction(action);
            companion.getBehaviorSettings().setRequestedUtilityTarget("");
        }
    }
}
