package dev.aicompanion.mod.ai;

public record DangerAssessment(
    double score,
    boolean immediateThreat,
    boolean shouldRecover,
    boolean safeToExplore
) {
}
