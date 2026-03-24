package dev.aicompanion.mod.gather;

final class NightRoutine {
    static final long RETURN_TIME = 12000L;
    static final long SLEEP_TIME = 13000L;
    static final long WAKE_TIME = 0L;

    boolean shouldReturnHome(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized >= RETURN_TIME;
    }

    String getCurrentAction(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        if (normalized >= SLEEP_TIME) {
            return "sleep";
        }
        if (normalized >= RETURN_TIME) {
            return "return_home";
        }
        if (normalized == WAKE_TIME) {
            return "wake_up";
        }
        return "active";
    }

    String statusCode(long timeOfDay) {
        return "routine:night:action=" + getCurrentAction(timeOfDay);
    }
}
