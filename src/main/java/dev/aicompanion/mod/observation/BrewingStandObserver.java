package dev.aicompanion.mod.observation;

public record BrewingStandObserver(int bottleCount, String ingredient, int fuel, int brewTime, String state) {
    public BrewingStandObserver {
        bottleCount = Math.max(0, bottleCount);
        ingredient = ObservationAdapterSupport.normalizeToken(ingredient);
        fuel = Math.max(0, fuel);
        brewTime = Math.max(0, brewTime);
        state = state == null || state.isBlank() ? "idle" : state;
    }

    public static BrewingStandObserver observe(int bottleCount, String ingredient, int fuel, int brewTime) {
        String state = brewTime > 0 ? "brewing" : (bottleCount > 0 && fuel > 0 ? "loaded" : "idle");
        return new BrewingStandObserver(bottleCount, ingredient, fuel, brewTime, state);
    }

    public String summary() {
        return "bottles=" + this.bottleCount + ",ingredient=" + this.ingredient + ",fuel=" + this.fuel + ",state=" + this.state;
    }

    public String statusCode() {
        return "observation:brewing_stand:bottles=" + this.bottleCount
            + ":ingredient=" + this.ingredient
            + ":fuel=" + this.fuel
            + ":brew_time=" + this.brewTime
            + ":state=" + this.state;
    }
}
