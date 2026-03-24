package dev.aicompanion.mod.observation.report;

public record EnvironmentReport(String biome, String weather, int visibility, String climate) {
    public static EnvironmentReport compile(String biome, String weather, int visibility) {
        String climate = visibility <= 30 ? "obscured" : ("thunder".equals(ObservationReportSupport.normalize(weather)) ? "storm" : "clear");
        return new EnvironmentReport(
            ObservationReportSupport.normalize(biome),
            ObservationReportSupport.normalize(weather),
            Math.max(0, Math.min(100, visibility)),
            climate
        );
    }

    public String statusCode() {
        return "observation:report:environment:biome=" + this.biome + ":weather=" + this.weather + ":visibility=" + this.visibility + ":climate=" + this.climate;
    }

    public String summary() {
        return "biome=" + this.biome + ",weather=" + this.weather + ",climate=" + this.climate;
    }
}
