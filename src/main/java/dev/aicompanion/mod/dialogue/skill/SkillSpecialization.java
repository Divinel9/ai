package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import dev.aicompanion.mod.memory.SkillMasteryTracker;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class SkillSpecialization {
    private static final String SPECIALIZATIONS_KEY = "SkillSpecializations";

    public enum Specialization {
        // Combat specializations
        BERSERKER("combat", "berserker", "Higher damage, lower defense", 1.3F),
        TANK("combat", "tank", "Higher defense, slower attack", 0.8F),
        ARCHER("combat", "archer", "Ranged preference, better dodge", 1.1F),

        // Mining specializations
        EXCAVATOR("mining", "excavator", "Faster mining, larger area", 1.4F),
        PROSPECTOR("mining", "prospector", "Better ore detection", 1.2F),

        // Farming specializations
        CULTIVATOR("farming", "cultivator", "Faster crop growth boost", 1.3F),
        RANCHER("farming", "rancher", "Better animal handling", 1.2F),

        // Building specializations
        ARCHITECT_SPEC("building", "architect", "Larger blueprint support", 1.2F),
        DECORATOR("building", "decorator", "Better aesthetic choices", 1.1F),

        // Trading specializations
        MERCHANT("trading", "merchant", "Better prices", 1.3F),
        DIPLOMAT("trading", "diplomat", "Faster reputation gain", 1.2F);

        private final String skillCode;
        private final String code;
        private final String description;
        private final float bonusMultiplier;

        Specialization(String skillCode, String code, String description, float bonusMultiplier) {
            this.skillCode = skillCode;
            this.code = code;
            this.description = description;
            this.bonusMultiplier = bonusMultiplier;
        }

        public String skillCode() {
            return this.skillCode;
        }

        public String code() {
            return this.code;
        }

        public String description() {
            return this.description;
        }

        public float bonusMultiplier() {
            return this.bonusMultiplier;
        }
    }

    private final EnumMap<SkillExperienceSystem.SkillType, Specialization> chosenSpecializations = new EnumMap<>(SkillExperienceSystem.SkillType.class);
    private String lastStatus = "skill.spec:idle";

    public boolean chooseSpecialization(SkillExperienceSystem.SkillType type, Specialization spec,
                                        SkillMasteryTracker masteryTracker) {
        try {
            if (type == null || spec == null || masteryTracker == null) {
                this.lastStatus = "skill.spec:null_param";
                return false;
            }
            if (!masteryTracker.isUnlocked(type, SkillMasteryTracker.MasteryLevel.EXPERT)) {
                this.lastStatus = "skill.spec:requires_expert=" + type.code();
                return false;
            }
            if (!spec.skillCode().equals(type.code())) {
                this.lastStatus = "skill.spec:mismatch=" + spec.code() + ":skill=" + type.code();
                return false;
            }
            if (this.chosenSpecializations.containsKey(type)) {
                this.lastStatus = "skill.spec:already_specialized=" + type.code();
                return false;
            }
            this.chosenSpecializations.put(type, spec);
            this.lastStatus = "skill.spec:chosen=" + spec.code() + ":skill=" + type.code();
            return true;
        } catch (Exception e) {
            this.lastStatus = "skill.spec:error=" + e.getMessage();
            return false;
        }
    }

    public Optional<Specialization> getSpecialization(SkillExperienceSystem.SkillType type) {
        return Optional.ofNullable(this.chosenSpecializations.get(type));
    }

    public List<Specialization> getAvailableSpecializations(SkillExperienceSystem.SkillType type) {
        List<Specialization> available = new ArrayList<>();
        try {
            if (type == null || this.chosenSpecializations.containsKey(type)) {
                return available;
            }
            for (Specialization spec : Specialization.values()) {
                if (spec.skillCode().equals(type.code())) {
                    available.add(spec);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SkillSpecialization] Swallowed exception", e); // return empty
        }
        return available;
    }

    public float getSpecializationBonus(SkillExperienceSystem.SkillType type) {
        try {
            Specialization spec = this.chosenSpecializations.get(type);
            return spec != null ? spec.bonusMultiplier() : 1.0F;
        } catch (Exception e) {
            return 1.0F;
        }
    }

    public boolean isSpecialized(SkillExperienceSystem.SkillType type) {
        return this.chosenSpecializations.containsKey(type);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound specs = new NbtCompound();
        for (Map.Entry<SkillExperienceSystem.SkillType, Specialization> entry : this.chosenSpecializations.entrySet()) {
            specs.putString(entry.getKey().code(), entry.getValue().code());
        }
        nbt.put(SPECIALIZATIONS_KEY, specs);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.chosenSpecializations.clear();
            if (!nbt.contains(SPECIALIZATIONS_KEY)) {
                return;
            }
            NbtCompound specs = nbt.getCompound(SPECIALIZATIONS_KEY);
            for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
                if (specs.contains(type.code())) {
                    String code = specs.getString(type.code());
                    for (Specialization spec : Specialization.values()) {
                        if (spec.code().equals(code) && spec.skillCode().equals(type.code())) {
                            this.chosenSpecializations.put(type, spec);
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            this.lastStatus = "skill.spec:load_error=" + e.getMessage();
        }
    }
}
