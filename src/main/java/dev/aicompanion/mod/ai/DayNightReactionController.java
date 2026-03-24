package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * 밤낮 전환 반응. 해질녘/해뜰녘에 status code.
 */
public final class DayNightReactionController {
    private static final long DUSK_START = 12000L;
    private static final long DAWN_START = 23000L;
    private static final int REACTION_COOLDOWN = 600;

    private boolean nightAnnounced;
    private boolean dawnAnnounced;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;

        if (timeOfDay >= DUSK_START && timeOfDay < DUSK_START + 200 && !this.nightAnnounced) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("time:dusk");
            this.nightAnnounced = true;
            this.dawnAnnounced = false;
            this.cooldown = REACTION_COOLDOWN;
        } else if (timeOfDay >= DAWN_START && !this.dawnAnnounced) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("time:dawn");
            this.dawnAnnounced = true;
            this.nightAnnounced = false;
            this.cooldown = REACTION_COOLDOWN;
        }
    }
}
