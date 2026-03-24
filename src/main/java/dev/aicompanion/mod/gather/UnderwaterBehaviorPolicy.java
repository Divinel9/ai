package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UnderwaterBehaviorPolicy {
    static final int MAX_AIR_TICKS = 300;
    static final int SURFACE_THRESHOLD = 100;
    static final int UNDERGROUND_Y_THRESHOLD = 50;
    static final int DARK_DANGER_LIGHT_LEVEL = 7;
    static final String SAFETY_CHECK_CODE = "safety.underground";

    private UnderwaterBehaviorPolicy() {
    }

    public static boolean isSubmerged(CompanionEntity companion) {
        return companion != null && companion.isSubmergedInWater();
    }

    public static int getAirRemaining(CompanionEntity companion) {
        if (companion == null) {
            return MAX_AIR_TICKS;
        }
        return Math.max(0, companion.getAir());
    }

    public static Optional<String> checkAir(int airRemaining) {
        return airRemaining < SURFACE_THRESHOLD ? Optional.of("env:underwater:surface_now") : Optional.empty();
    }

    public static List<String> getUndergroundSafetyChecks(int currentY, int lightLevel, boolean hasLavaNearby) {
        List<String> checks = new ArrayList<>();
        if (currentY < UNDERGROUND_Y_THRESHOLD) {
            checks.add(SAFETY_CHECK_CODE + ":deep_zone");
        }
        if (lightLevel <= DARK_DANGER_LIGHT_LEVEL) {
            checks.add(SAFETY_CHECK_CODE + ":torch");
        }
        if (hasLavaNearby) {
            checks.add(SAFETY_CHECK_CODE + ":lava");
        }
        return checks;
    }
}
