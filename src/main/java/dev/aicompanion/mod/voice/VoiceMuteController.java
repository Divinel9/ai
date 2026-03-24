package dev.aicompanion.mod.voice;

public final class VoiceMuteController {
    private boolean manuallyMuted;
    private long mutedUntilTick;

    public MuteState update(boolean manualMute, long currentTick, long muteDurationTicks) {
        this.manuallyMuted = manualMute;
        if (muteDurationTicks > 0L) {
            this.mutedUntilTick = Math.max(this.mutedUntilTick, currentTick + muteDurationTicks);
        }
        boolean active = this.manuallyMuted || currentTick < this.mutedUntilTick;
        long remaining = active && !this.manuallyMuted ? Math.max(0L, this.mutedUntilTick - currentTick) : 0L;
        return new MuteState(active, this.manuallyMuted, remaining);
    }

    public void clearTimedMute() {
        this.mutedUntilTick = 0L;
    }

    public record MuteState(boolean active, boolean manual, long remainingTicks) {
    }
}
