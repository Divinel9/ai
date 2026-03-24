package dev.aicompanion.mod.gather.environment;

public final class NetherFortressBehavior {
    public static final int BLAZE_ENGAGE_DISTANCE = 12;

    private NetherFortressBehavior() {
    }

    public static String adaptToFortress(boolean hasFireResistance) {
        return hasFireResistance ? "env:fortress:action=advance:blaze_range=" + BLAZE_ENGAGE_DISTANCE : "env:fortress:action=avoid";
    }
}
