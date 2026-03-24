package dev.aicompanion.mod.dialogue;

public final class InjuryCommentary {
    public InjuryLine comment(double healthRatio, boolean debuffed, boolean recentBigHit) {
        String focus = healthRatio < 0.3D ? "critical" : debuffed ? "recover" : recentBigHit ? "stabilize" : "minor";
        String message = "dialogue:injury:focus=" + focus + ":health=" + String.format(java.util.Locale.ROOT, "%.2f", healthRatio);
        return new InjuryLine(message, focus, healthRatio < 0.5D || debuffed);
    }

    public record InjuryLine(String message, String focus, boolean caution) {
    }
}
