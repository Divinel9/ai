package dev.aicompanion.mod.memory;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;

public final class SkillMasteryTracker {
    private static final String MASTERY_KEY = "SkillMastery";

    public enum MasteryLevel {
        NOVICE(1, "novice"),
        APPRENTICE(10, "apprentice"),
        SKILLED(25, "skilled"),
        EXPERT(50, "expert"),
        MASTER(75, "master");

        private final int requiredLevel;
        private final String code;

        MasteryLevel(int requiredLevel, String code) {
            this.requiredLevel = requiredLevel;
            this.code = code;
        }

        public int requiredLevel() {
            return this.requiredLevel;
        }

        public String code() {
            return this.code;
        }

        public static MasteryLevel fromLevel(int level) {
            MasteryLevel result = NOVICE;
            for (MasteryLevel m : values()) {
                if (level >= m.requiredLevel) {
                    result = m;
                }
            }
            return result;
        }
    }

    private final EnumMap<SkillExperienceSystem.SkillType, MasteryLevel> masteryLevels = new EnumMap<>(SkillExperienceSystem.SkillType.class);
    private String lastStatus = "skill.mastery:idle";
    private String lastMasteryChange = "";

    public SkillMasteryTracker() {
        for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
            this.masteryLevels.put(type, MasteryLevel.NOVICE);
        }
    }

    public boolean updateFromLevels(SkillExperienceSystem xpSystem) {
        try {
            if (xpSystem == null) {
                return false;
            }
            boolean changed = false;
            for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
                int level = xpSystem.getLevel(type);
                MasteryLevel newMastery = MasteryLevel.fromLevel(level);
                MasteryLevel oldMastery = this.masteryLevels.getOrDefault(type, MasteryLevel.NOVICE);
                if (newMastery.ordinal() > oldMastery.ordinal()) {
                    this.masteryLevels.put(type, newMastery);
                    this.lastMasteryChange = type.code() + ":" + newMastery.code();
                    this.lastStatus = "skill.mastery:promoted=" + type.code() + ":to=" + newMastery.code();
                    changed = true;
                }
            }
            return changed;
        } catch (Exception e) {
            this.lastStatus = "skill.mastery:error=" + e.getMessage();
            return false;
        }
    }

    public MasteryLevel getMastery(SkillExperienceSystem.SkillType type) {
        return this.masteryLevels.getOrDefault(type, MasteryLevel.NOVICE);
    }

    public boolean canTeachPlayer(SkillExperienceSystem.SkillType type) {
        return getMastery(type) == MasteryLevel.MASTER;
    }

    public boolean isUnlocked(SkillExperienceSystem.SkillType type, MasteryLevel requiredMastery) {
        try {
            MasteryLevel current = getMastery(type);
            return current.ordinal() >= requiredMastery.ordinal();
        } catch (Exception e) {
            return false;
        }
    }

    public Optional<String> getTeachingTip(SkillExperienceSystem.SkillType type) {
        if (!canTeachPlayer(type)) {
            return Optional.empty();
        }
        String tip = switch (type) {
            case COMBAT -> "Always keep a shield ready and watch for attack patterns.";
            case MINING -> "The best diamond level is Y=-59. Strip mining is most efficient.";
            case BUILDING -> "Use scaffolding for tall builds and plan foundations first.";
            case FARMING -> "Bone meal accelerates growth. Water hydrates farmland in a 4-block radius.";
            case TRADING -> "Cure zombie villagers for massive discounts.";
            case EXPLORATION -> "Mark your path with torches and keep a compass.";
            case CRAFTING -> "Always carry a crafting table. Efficiency matters.";
        };
        return Optional.of(tip);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public String lastMasteryChange() {
        return this.lastMasteryChange;
    }

    public void clearMasteryChangeNotification() {
        this.lastMasteryChange = "";
    }

    public Map<SkillExperienceSystem.SkillType, MasteryLevel> allMasteries() {
        return new EnumMap<>(this.masteryLevels);
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound masteryNbt = new NbtCompound();
        for (Map.Entry<SkillExperienceSystem.SkillType, MasteryLevel> entry : this.masteryLevels.entrySet()) {
            masteryNbt.putString(entry.getKey().code(), entry.getValue().code());
        }
        nbt.put(MASTERY_KEY, masteryNbt);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            if (!nbt.contains(MASTERY_KEY)) {
                return;
            }
            NbtCompound masteryNbt = nbt.getCompound(MASTERY_KEY);
            for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
                if (masteryNbt.contains(type.code())) {
                    String code = masteryNbt.getString(type.code());
                    for (MasteryLevel m : MasteryLevel.values()) {
                        if (m.code().equals(code)) {
                            this.masteryLevels.put(type, m);
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            this.lastStatus = "skill.mastery:load_error=" + e.getMessage();
        }
    }
}
