package dev.aicompanion.mod.observation;

public record SkyConditionObserver(String skyState, int cloudCover, int visibility, boolean stormFront) {
    public static SkyConditionObserver observe(boolean thundering, boolean raining, int visibility) {
        String state = thundering ? "thunder" : (raining ? "rain" : (visibility >= 80 ? "clear" : "overcast"));
        int cloudCover = thundering ? 100 : (raining ? 80 : Math.max(0, 100 - visibility));
        return new SkyConditionObserver(state, cloudCover, Math.max(0, Math.min(100, visibility)), thundering);
    }

    public String statusCode() {
        return "observation:sky_condition:state=" + this.skyState + ":cloud_cover=" + this.cloudCover + ":visibility=" + this.visibility + ":storm_front=" + this.stormFront;
    }

    public String summary() {
        return "state=" + this.skyState + ",visibility=" + this.visibility;
    }
}
