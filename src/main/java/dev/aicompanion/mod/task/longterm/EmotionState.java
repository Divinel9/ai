package dev.aicompanion.mod.task.longterm;

public enum EmotionState {
    CALM(1.0D, 1.0D, true),
    EXCITED(1.4D, 1.2D, true),
    HAPPY(1.2D, 1.1D, true),
    SAD(0.7D, 0.85D, true),
    ANGRY(1.1D, 1.15D, true),
    AFRAID(0.8D, 1.25D, true),
    BORED(0.6D, 0.9D, true),
    TIRED(0.5D, 0.7D, false);

    private final double motivationModifier;
    private final double speedModifier;
    private final boolean canWork;

    EmotionState(double motivationModifier, double speedModifier, boolean canWork) {
        this.motivationModifier = motivationModifier;
        this.speedModifier = speedModifier;
        this.canWork = canWork;
    }

    public double getMotivationModifier() {
        return this.motivationModifier;
    }

    public double getSpeedModifier() {
        return this.speedModifier;
    }

    public boolean canWork() {
        return this.canWork;
    }
}
