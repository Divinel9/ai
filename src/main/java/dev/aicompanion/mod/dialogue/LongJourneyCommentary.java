package dev.aicompanion.mod.dialogue;

public final class LongJourneyCommentary {
    public JourneyLine comment(double distanceTraveled, boolean lowFood, boolean nearDestination) {
        String focus = nearDestination ? "final_push" : lowFood ? "resupply" : distanceTraveled > 1000.0D ? "endurance" : "travel";
        String message = "dialogue:long_journey:focus=" + focus + ":distance=" + String.format(java.util.Locale.ROOT, "%.1f", distanceTraveled);
        return new JourneyLine(message, focus);
    }

    public record JourneyLine(String message, String focus) {
    }
}
