package dev.aicompanion.mod.event;

import net.minecraft.util.math.BlockPos;

/**
 * Fired when the companion detects a danger in the environment.
 * Contains danger type, severity (0.0-1.0), and the location of the danger.
 */
public final class DangerDetectedEvent extends CompanionEvent {
    private final String dangerType;
    private final double severity;
    private final BlockPos location;

    public DangerDetectedEvent(String source, String dangerType, double severity, BlockPos location) {
        super(source, "danger_detected", true);
        this.dangerType = dangerType;
        this.severity = Math.max(0.0D, Math.min(1.0D, severity));
        this.location = location;
    }

    public String getDangerType() {
        return this.dangerType;
    }

    public double getSeverity() {
        return this.severity;
    }

    public BlockPos getLocation() {
        return this.location;
    }

    public boolean isCritical() {
        return this.severity >= 0.8D;
    }

    @Override
    public String toString() {
        return "DangerDetectedEvent[type=" + this.dangerType + ", severity=" + this.severity
                + ", pos=" + this.location + "]";
    }
}
