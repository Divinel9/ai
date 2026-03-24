package dev.aicompanion.mod.gather;

final class AnimalHusbandrySkill {
    static final int HUSBANDRY_XP_PER_LEVEL = 120;

    private int experience;

    void addExperience(String action, int amount) {
        int multiplier = switch (action == null ? "" : action.toLowerCase(java.util.Locale.ROOT)) {
            case "breed" -> 2;
            case "heal", "rescue" -> 3;
            default -> 1;
        };
        this.experience += Math.max(0, amount) * multiplier;
    }

    int getLevel() {
        return this.experience / HUSBANDRY_XP_PER_LEVEL;
    }

    String emitCode() {
        return "animal:husbandry_skill:xp=" + this.experience + ":level=" + getLevel();
    }
}
