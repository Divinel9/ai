package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class TimeObserver {
    private boolean lastNight;

    public String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
            return "";
        }
        long timeOfDay = Math.floorMod(companion.getWorld().getTimeOfDay(), 24000L);
        boolean night = timeOfDay >= 13000L && timeOfDay < 23000L;
        String response = "";
        if (night && !this.lastNight && isIdle(companion)) {
            queueUtility(companion, "secure_shelter");
            response = ResponseTemplateLoader.get("time.night_shelter", "dialogue:time:night_shelter");
        } else if (!night && this.lastNight) {
            response = ResponseTemplateLoader.get("time.morning", "dialogue:time:morning");
        }
        this.lastNight = night;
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
