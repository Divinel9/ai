package dev.aicompanion.mod.gather;

final class AnimalIronGolemManager {
    String emitCode(int golems, int villagers, boolean patrol) {
        return "animal:iron_golem:golems=" + Math.max(0, golems)
            + ":villagers=" + Math.max(0, villagers)
            + ":patrol=" + patrol;
    }
}
