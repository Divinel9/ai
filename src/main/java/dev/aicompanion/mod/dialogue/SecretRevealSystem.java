package dev.aicompanion.mod.dialogue;

public final class SecretRevealSystem {
    public SecretLine reveal(int trustLevel, boolean sharedAdventure, boolean privateMoment) {
        String tier = trustLevel >= 90 && privateMoment ? "deep" : trustLevel >= 70 && sharedAdventure ? "warm" : "guarded";
        String message = "dialogue:secret_reveal:tier=" + tier;
        return new SecretLine(message, tier, !"guarded".equals(tier));
    }

    public record SecretLine(String message, String tier, boolean revealed) {
    }
}
