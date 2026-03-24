package dev.aicompanion.mod.gather;

final class FarmingExperienceTracker {
    static final int XP_PER_LEVEL = 100;

    private int experience;

    void addExperience(String action, int amount) {
        this.experience += Math.max(0, amount);
    }

    int getLevel() {
        return this.experience / XP_PER_LEVEL;
    }

    int getExperience() {
        return this.experience;
    }

    String emitCode() {
        return "farm:xp:total=" + Math.max(0, this.experience) + ":level=" + getLevel();
    }
}
