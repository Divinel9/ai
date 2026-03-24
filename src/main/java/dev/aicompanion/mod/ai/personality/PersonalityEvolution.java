package dev.aicompanion.mod.ai.personality;

import dev.aicompanion.mod.dialogue.PlayerStyleMirror;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;

public final class PersonalityEvolution {
    static final int COMBAT_EVOLVE_THRESHOLD = 100;
    static final int EXPLORE_EVOLVE_THRESHOLD = 100;
    static final int COMMAND_EVOLVE_THRESHOLD = 100;
    static final int COMBAT_GROWTH_THRESHOLD = 10;
    static final int EXPLORE_GROWTH_THRESHOLD = 10;
    static final int COMMAND_GROWTH_THRESHOLD = 20;
    static final double EVOLVE_INCREMENT = 0.05D;
    public static final int EVOLUTION_INTERVAL_DAYS = 7;
    private static final String NBT_EXPERIENCE_KEY = "personality_experience";
    private static final String NBT_TENDENCY_KEY = "personality_tendency";
    private static final String EXPERIENCE_COMBAT_KEY = "combat";
    private static final String EXPERIENCE_EXPLORE_KEY = "explore";
    private static final String EXPERIENCE_COMMAND_KEY = "command";
    private final Map<String, Integer> experienceCounts = new HashMap<>();
    private final Map<PersonalityType, Double> tendencies = new HashMap<>();

    public void recordExperience(String experienceType) {
        if (experienceType != null && !experienceType.isBlank()) {
            this.experienceCounts.put(experienceType, this.experienceCounts.getOrDefault(experienceType, 0) + 1);
        }
    }

    public Optional<PersonalityType> evaluateEvolution(PersonalityType current) {
        if (this.experienceCounts.getOrDefault("combat", 0) >= COMBAT_EVOLVE_THRESHOLD && current != PersonalityType.BRAVE) {
            return Optional.of(PersonalityType.BRAVE);
        }
        if (this.experienceCounts.getOrDefault("explore", 0) >= EXPLORE_EVOLVE_THRESHOLD && current != PersonalityType.CURIOUS) {
            return Optional.of(PersonalityType.CURIOUS);
        }
        if (this.experienceCounts.getOrDefault("command", 0) >= COMMAND_EVOLVE_THRESHOLD && current != PersonalityType.LOYAL) {
            return Optional.of(PersonalityType.LOYAL);
        }
        return Optional.empty();
    }

    public void recordCombat() {
        recordAndGrow("combat", PersonalityType.BRAVE, COMBAT_GROWTH_THRESHOLD);
    }

    public void recordExploration() {
        recordAndGrow("explore", PersonalityType.CURIOUS, EXPLORE_GROWTH_THRESHOLD);
    }

    public void recordCommand() {
        recordAndGrow("command", PersonalityType.LOYAL, COMMAND_GROWTH_THRESHOLD);
    }

    public double getTendency(PersonalityType type) {
        return this.tendencies.getOrDefault(type, 0.0D);
    }

    public PersonalityType dominantTendency(PersonalityType fallback) {
        PersonalityType resolvedFallback = fallback == null ? PersonalityType.CURIOUS : fallback;
        PersonalityType best = resolvedFallback;
        double bestValue = getTendency(resolvedFallback);
        for (PersonalityType type : PersonalityType.values()) {
            double tendency = getTendency(type);
            if (tendency > bestValue) {
                best = type;
                bestValue = tendency;
            }
        }
        return best;
    }

    public double dominantTendencyValue(PersonalityType fallback) {
        PersonalityType dominant = dominantTendency(fallback);
        return getTendency(dominant);
    }

    public int getExperienceCount(String experienceType) {
        if (experienceType == null || experienceType.isBlank()) {
            return 0;
        }
        return this.experienceCounts.getOrDefault(experienceType, 0);
    }

    public SocialStyle evolveSocialStyle(SocialStyle current, PlayerStyleMirror mirror, long gameDays) {
        SocialStyle resolvedCurrent = current == null ? SocialStyle.ADAPTIVE : current;
        if (mirror == null || gameDays < EVOLUTION_INTERVAL_DAYS || gameDays % EVOLUTION_INTERVAL_DAYS != 0L) {
            return resolvedCurrent;
        }
        SocialStyle adapted = mirror.adaptedStyle();
        return adapted == null ? resolvedCurrent : adapted;
    }

    public String emitEvolutionDialogue(SocialStyle oldStyle, SocialStyle newStyle) {
        if (oldStyle == null || newStyle == null || oldStyle == newStyle) {
            return "";
        }
        return "dialogue:evolution:social_style:" + oldStyle.name().toLowerCase(java.util.Locale.ROOT)
            + "_to_" + newStyle.name().toLowerCase(java.util.Locale.ROOT);
    }

    public String growthStatus(PersonalityType current) {
        PersonalityType resolvedCurrent = current == null ? PersonalityType.CURIOUS : current;
        PersonalityType dominant = dominantTendency(resolvedCurrent);
        return "personality:growth:combat="
            + getExperienceCount(EXPERIENCE_COMBAT_KEY)
            + ":explore="
            + getExperienceCount(EXPERIENCE_EXPLORE_KEY)
            + ":command="
            + getExperienceCount(EXPERIENCE_COMMAND_KEY)
            + ":dominant="
            + dominant.name().toLowerCase(java.util.Locale.ROOT)
            + ":tendency="
            + String.format(java.util.Locale.ROOT, "%.2f", dominantTendencyValue(resolvedCurrent));
    }

    public EvolutionSnapshot buildEvolutionSnapshot(PersonalityType current) {
        PersonalityType resolvedCurrent = current == null ? PersonalityType.CURIOUS : current;
        PersonalityType dominant = dominantTendency(resolvedCurrent);
        PersonalityType next = evaluateEvolution(resolvedCurrent).orElse(dominant);
        return new EvolutionSnapshot(resolvedCurrent, dominant, next, growthStatus(resolvedCurrent));
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound experienceNbt = new NbtCompound();
        experienceNbt.putInt(EXPERIENCE_COMBAT_KEY, getExperienceCount(EXPERIENCE_COMBAT_KEY));
        experienceNbt.putInt(EXPERIENCE_EXPLORE_KEY, getExperienceCount(EXPERIENCE_EXPLORE_KEY));
        experienceNbt.putInt(EXPERIENCE_COMMAND_KEY, getExperienceCount(EXPERIENCE_COMMAND_KEY));
        nbt.put(NBT_EXPERIENCE_KEY, experienceNbt);

        NbtCompound tendencyNbt = new NbtCompound();
        for (PersonalityType type : PersonalityType.values()) {
            tendencyNbt.putDouble(type.name().toLowerCase(java.util.Locale.ROOT), getTendency(type));
        }
        nbt.put(NBT_TENDENCY_KEY, tendencyNbt);
    }

    public void readNbt(NbtCompound nbt) {
        this.experienceCounts.clear();
        this.tendencies.clear();
        if (nbt == null || nbt.isEmpty()) {
            return;
        }
        NbtCompound experienceNbt = nbt.contains(NBT_EXPERIENCE_KEY) ? nbt.getCompound(NBT_EXPERIENCE_KEY) : nbt;
        restoreExperience(experienceNbt, EXPERIENCE_COMBAT_KEY);
        restoreExperience(experienceNbt, EXPERIENCE_EXPLORE_KEY);
        restoreExperience(experienceNbt, EXPERIENCE_COMMAND_KEY);

        if (!nbt.contains(NBT_TENDENCY_KEY)) {
            return;
        }
        NbtCompound tendencyNbt = nbt.getCompound(NBT_TENDENCY_KEY);
        for (PersonalityType type : PersonalityType.values()) {
            String key = type.name().toLowerCase(java.util.Locale.ROOT);
            if (tendencyNbt.contains(key)) {
                this.tendencies.put(type, tendencyNbt.getDouble(key));
            }
        }
    }

    private void recordAndGrow(String key, PersonalityType type, int threshold) {
        int count = this.experienceCounts.getOrDefault(key, 0) + 1;
        this.experienceCounts.put(key, count);
        if (count >= threshold) {
            this.tendencies.put(type, getTendency(type) + EVOLVE_INCREMENT);
        }
    }

    private void restoreExperience(NbtCompound nbt, String key) {
        if (nbt.contains(key)) {
            this.experienceCounts.put(key, Math.max(0, nbt.getInt(key)));
        }
    }

    public record EvolutionSnapshot(
        PersonalityType current,
        PersonalityType dominant,
        PersonalityType nextCandidate,
        String growthStatus
    ) {
    }
}
