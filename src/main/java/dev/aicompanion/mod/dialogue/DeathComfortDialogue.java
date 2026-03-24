package dev.aicompanion.mod.dialogue;

public final class DeathComfortDialogue {
    public ComfortLine comfort(boolean gearRecoverable, boolean repeatedDeath, boolean safeSpawn) {
        String focus = gearRecoverable ? "recover" : repeatedDeath ? "encourage" : safeSpawn ? "reset" : "steady";
        String message = "dialogue:death_comfort:focus=" + focus;
        return new ComfortLine(message, focus, gearRecoverable);
    }

    public record ComfortLine(String message, String focus, boolean recoveryHope) {
    }
}
