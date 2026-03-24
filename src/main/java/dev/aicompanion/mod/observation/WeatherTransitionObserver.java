package dev.aicompanion.mod.observation;

public final class WeatherTransitionObserver {
    private boolean lastRaining;
    private boolean lastThundering;
    private int rainTransitions;
    private int thunderTransitions;
    private String lastTransition = "none";

    public String observe(boolean raining, boolean thundering) {
        try {
            String transition = "none";
            if (thundering && !this.lastThundering) {
                transition = "thunder_start";
                this.thunderTransitions++;
            } else if (!thundering && this.lastThundering) {
                transition = "thunder_stop";
            } else if (raining && !this.lastRaining) {
                transition = "rain_start";
                this.rainTransitions++;
            } else if (!raining && this.lastRaining) {
                transition = "rain_stop";
            }
            this.lastRaining = raining;
            this.lastThundering = thundering;
            if (!"none".equals(transition)) {
                this.lastTransition = transition;
            }
            return statusCode(transition);
        } catch (Exception e) {
            return statusCode("error");
        }
    }

    public String getLastTransition() {
        return this.lastTransition;
    }

    public int getRainTransitions() {
        return this.rainTransitions;
    }

    public int getThunderTransitions() {
        return this.thunderTransitions;
    }

    public String statusCode(String transition) {
        return "observation:weather_transition:event=" + transition
            + ":rain_count=" + this.rainTransitions
            + ":thunder_count=" + this.thunderTransitions;
    }
}
