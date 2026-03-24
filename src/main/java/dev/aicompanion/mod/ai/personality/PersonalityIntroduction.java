package dev.aicompanion.mod.ai.personality;

import java.util.Optional;

public final class PersonalityIntroduction {
    static final String INTRO_PREFIX = "personality:introduce:";
    private boolean introduced;

    public String getIntroductionStatusCode(PersonalityType type) {
        PersonalityType resolved = type == null ? PersonalityType.BRAVE : type;
        return INTRO_PREFIX + resolved.name().toLowerCase();
    }

    public Optional<String> tryIntroduce(PersonalityType type) {
        if (this.introduced) return Optional.empty();
        this.introduced = true;
        return Optional.of(getIntroductionStatusCode(type));
    }

    public String getIntroductionLine(PersonalityType type, double trustLevel) {
        String trustBand = trustLevel >= 0.8D ? "warm" : trustLevel >= 0.4D ? "neutral" : "formal";
        return getIntroductionStatusCode(type) + ":tone=" + trustBand;
    }

    public boolean isIntroduced() { return this.introduced; }
    public void reset() { this.introduced = false; }
}
