package dev.aicompanion.mod.observation.report;

import java.util.ArrayList;
import java.util.List;

public final class EnvironmentSafetyReport {
    private final List<String> dangerZones = new ArrayList<>();
    private final List<String> mobSpawningAreas = new ArrayList<>();
    private int unlitAreas;
    private String overallSafety = "unknown";

    public String generate(List<String> dangers, List<String> spawning, int unlit) {
        try {
            this.dangerZones.clear();
            if (dangers != null) {
                dangers.stream().filter(d -> d != null && !d.isBlank()).limit(20).forEach(this.dangerZones::add);
            }
            this.mobSpawningAreas.clear();
            if (spawning != null) {
                spawning.stream().filter(s -> s != null && !s.isBlank()).limit(20).forEach(this.mobSpawningAreas::add);
            }
            this.unlitAreas = Math.max(0, unlit);
            this.overallSafety = assessSafety();
            return statusCode();
        } catch (Exception e) {
            return "report:environment_safety:error";
        }
    }

    private String assessSafety() {
        int risk = this.dangerZones.size() * 3 + this.mobSpawningAreas.size() * 2 + this.unlitAreas;
        if (risk == 0) {
            return "safe";
        }
        if (risk <= 5) {
            return "low_risk";
        }
        if (risk <= 15) {
            return "moderate_risk";
        }
        return "high_risk";
    }

    public String summary() {
        return "Safety: " + this.overallSafety
            + ", dangers: " + this.dangerZones.size()
            + ", spawn areas: " + this.mobSpawningAreas.size()
            + ", unlit: " + this.unlitAreas + ".";
    }

    public String statusCode() {
        return "report:environment_safety:safety=" + this.overallSafety
            + ":dangers=" + this.dangerZones.size()
            + ":spawn_areas=" + this.mobSpawningAreas.size()
            + ":unlit=" + this.unlitAreas;
    }
}
