package dev.aicompanion.mod.entity;

public final class CompanionExperienceSystem {
    private static final int XP_PER_LEVEL = 100;
    private int totalXp;

    public void addXp(int amount) {
        this.totalXp += Math.max(0, amount);
    }

    public int getTotalXp() {
        return this.totalXp;
    }

    public int getLevel() {
        return this.totalXp / XP_PER_LEVEL;
    }

    public int getXpInCurrentLevel() {
        return this.totalXp % XP_PER_LEVEL;
    }

    public int xpToNextLevel() {
        return XP_PER_LEVEL - getXpInCurrentLevel();
    }

    public static int xpForAction(String action) {
        if (action == null) return 0;
        return switch (action) {
            case "kill" -> 15;
            case "gather" -> 5;
            case "build" -> 10;
            case "craft" -> 8;
            case "explore" -> 3;
            default -> 1;
        };
    }

    public static int xpPerLevel() {
        return XP_PER_LEVEL;
    }

    public void reset() {
        this.totalXp = 0;
    }
}
