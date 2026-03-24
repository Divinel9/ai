package dev.aicompanion.mod.observation;

public record SeasonalChangeDetector(String season, int confidence, int daylightShift, int foliageShift) {
    public static SeasonalChangeDetector detect(long gameDay, int daylightShift, int foliageShift) {
        int seasonIndex = Math.floorMod((int) (gameDay / 24L), 4);
        String season = switch (seasonIndex) {
            case 0 -> "spring";
            case 1 -> "summer";
            case 2 -> "autumn";
            default -> "winter";
        };
        int confidence = Math.max(0, Math.min(100, 60 + Math.abs(daylightShift) + Math.abs(foliageShift)));
        return new SeasonalChangeDetector(season, confidence, daylightShift, foliageShift);
    }

    public String statusCode() {
        return "observation:seasonal_change:season=" + this.season + ":confidence=" + this.confidence + ":daylight_shift=" + this.daylightShift + ":foliage_shift=" + this.foliageShift;
    }

    public String summary() {
        return "season=" + this.season + ",confidence=" + this.confidence;
    }
}
