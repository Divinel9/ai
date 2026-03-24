package dev.aicompanion.mod.observation;

public record DaylightCycleTracker(String phase, long ticksIntoPhase, long ticksUntilTransition, String transitionTo, boolean night) {
    private static final long FULL_DAY = 24000L;
    private static final long DAWN_END = 1000L;
    private static final long DAY_END = 12000L;
    private static final long DUSK_END = 13000L;

    public DaylightCycleTracker {
        phase = phase == null || phase.isBlank() ? "day" : phase;
        ticksIntoPhase = Math.max(0L, ticksIntoPhase);
        ticksUntilTransition = Math.max(0L, ticksUntilTransition);
        transitionTo = transitionTo == null || transitionTo.isBlank() ? "day" : transitionTo;
    }

    public static DaylightCycleTracker track(long timeOfDay, long previousTimeOfDay) {
        long normalized = Math.floorMod(timeOfDay, FULL_DAY);
        String phase = phaseOf(normalized);
        long phaseStart = switch (phase) {
            case "dawn" -> 0L;
            case "day" -> DAWN_END;
            case "dusk" -> DAY_END;
            default -> DUSK_END;
        };
        long transitionTick = switch (phase) {
            case "dawn" -> DAWN_END;
            case "day" -> DAY_END;
            case "dusk" -> DUSK_END;
            default -> FULL_DAY;
        };
        String transitionTo = switch (phase) {
            case "dawn" -> "day";
            case "day" -> "dusk";
            case "dusk" -> "night";
            default -> "dawn";
        };
        return new DaylightCycleTracker(
            phase,
            normalized - phaseStart,
            transitionTick - normalized,
            transitionTo,
            "night".equals(phase)
        );
    }

    public String summary() {
        return "phase=" + this.phase + ",into=" + this.ticksIntoPhase + ",next=" + this.transitionTo + ",eta=" + this.ticksUntilTransition;
    }

    public String statusCode() {
        return "observation:daylight_cycle:phase=" + this.phase
            + ":ticks_into=" + this.ticksIntoPhase
            + ":ticks_until=" + this.ticksUntilTransition
            + ":transition=" + this.transitionTo
            + ":night=" + this.night;
    }

    private static String phaseOf(long normalized) {
        if (normalized < DAWN_END) {
            return "dawn";
        }
        if (normalized < DAY_END) {
            return "day";
        }
        if (normalized < DUSK_END) {
            return "dusk";
        }
        return "night";
    }
}
