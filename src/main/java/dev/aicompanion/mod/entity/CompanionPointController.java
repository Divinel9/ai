package dev.aicompanion.mod.entity;

public final class CompanionPointController {
    private static final int POINT_DURATION_TICKS = 40;
    private int pointTicks;
    private double targetX, targetY, targetZ;

    public void pointAt(double x, double y, double z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        this.pointTicks = POINT_DURATION_TICKS;
    }

    public void tick() {
        if (this.pointTicks > 0) this.pointTicks--;
    }

    public boolean isPointing() {
        return this.pointTicks > 0;
    }

    public double getTargetX() { return this.targetX; }
    public double getTargetY() { return this.targetY; }
    public double getTargetZ() { return this.targetZ; }

    public int remainingTicks() { return this.pointTicks; }

    public static int pointDuration() { return POINT_DURATION_TICKS; }
}
