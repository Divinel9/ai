package dev.aicompanion.mod.observation;

public record StarMapObserver(String dominantConstellation, int visibleStars, int clarity, int navigationBonus) {
    public static StarMapObserver observe(int visibleStars, int cloudCover) {
        int clarity = Math.max(0, Math.min(100, visibleStars * 5 - cloudCover));
        String constellation = clarity >= 80 ? "north_anchor" : (clarity >= 50 ? "trail_path" : "dim_field");
        return new StarMapObserver(constellation, Math.max(0, visibleStars), clarity, clarity / 10);
    }

    public String statusCode() {
        return "observation:star_map:constellation=" + this.dominantConstellation + ":visible_stars=" + this.visibleStars + ":clarity=" + this.clarity + ":navigation_bonus=" + this.navigationBonus;
    }

    public String summary() {
        return "constellation=" + this.dominantConstellation + ",clarity=" + this.clarity;
    }
}
