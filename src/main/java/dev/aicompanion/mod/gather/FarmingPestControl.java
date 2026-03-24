package dev.aicompanion.mod.gather;

final class FarmingPestControl {
    record PestPlan(String threat, int pressure, boolean patrolNeeded) {}

    PestPlan plan(int nearbyHostiles, int fenceBreaks, int lightLevel) {
        int pressure = Math.max(0, nearbyHostiles * 20 + fenceBreaks * 15 + Math.max(0, 7 - lightLevel) * 4);
        String threat = pressure >= 60 ? "high" : pressure >= 30 ? "watch" : "clear";
        return new PestPlan(threat, pressure, pressure >= 30);
    }

    String emitCode(PestPlan plan) {
        PestPlan resolved = plan == null ? new PestPlan("clear", 0, false) : plan;
        return "farm:pest_control:threat=" + resolved.threat()
            + ":pressure=" + resolved.pressure()
            + ":patrol=" + resolved.patrolNeeded();
    }
}
