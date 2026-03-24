package dev.aicompanion.mod.dialogue.skill;

public enum SkillCategory {
    COMBAT("combat"),
    DIALOGUE("dialogue"),
    BUILDING("building"),
    MINING("mining"),
    FARMING("farming"),
    TRADING("trading"),
    UTILITY("utility");

    private final String code;

    SkillCategory(String code) {
        this.code = code;
    }

    public String code() {
        return this.code;
    }
}
