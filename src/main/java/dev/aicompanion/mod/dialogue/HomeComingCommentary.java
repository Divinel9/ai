package dev.aicompanion.mod.dialogue;

public final class HomeComingCommentary {
    public HomeLine comment(double distanceToHome, boolean carryingLoot, boolean night) {
        String focus = distanceToHome <= 40.0D ? "arrive" : night ? "hurry" : carryingLoot ? "secure_loot" : "return";
        String message = "dialogue:home_coming:distance=" + String.format(java.util.Locale.ROOT, "%.1f", distanceToHome) + ":focus=" + focus;
        return new HomeLine(message, focus, carryingLoot);
    }

    public record HomeLine(String message, String focus, boolean carryingLoot) {
    }
}
