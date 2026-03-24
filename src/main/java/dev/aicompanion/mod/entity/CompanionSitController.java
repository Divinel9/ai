package dev.aicompanion.mod.entity;

public final class CompanionSitController {
    private boolean sitting;

    public void sit() {
        this.sitting = true;
    }

    public void stand() {
        this.sitting = false;
    }

    public boolean isSitting() {
        return this.sitting;
    }

    public void toggle() {
        this.sitting = !this.sitting;
    }

    public static boolean applySneaking(boolean sitting) {
        return sitting;
    }

    public String statusCode() {
        return "sit:" + (this.sitting ? "true" : "false");
    }
}
