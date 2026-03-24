package dev.aicompanion.mod.util;

public final class TickTimer {
    private int remaining;
    private boolean expired;

    public TickTimer(int ticks) {
        this.remaining = Math.max(0, ticks);
        this.expired = false;
    }

    public boolean tick() {
        if (this.remaining > 0) {
            this.remaining--;
        }
        if (this.remaining <= 0) {
            this.expired = true;
        }
        return this.expired && this.remaining <= 0;
    }

    public boolean isExpired() {
        return this.expired;
    }

    public void reset(int ticks) {
        this.remaining = Math.max(0, ticks);
        this.expired = false;
    }
}
