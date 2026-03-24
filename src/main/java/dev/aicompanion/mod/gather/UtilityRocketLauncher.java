package dev.aicompanion.mod.gather;

final class UtilityRocketLauncher {
    String emitCode(int rockets, int flightDuration, boolean elytraReady) {
        return "utility:rocket:rockets=" + Math.max(0, rockets)
            + ":flight=" + Math.max(0, flightDuration)
            + ":elytra=" + elytraReady;
    }
}
