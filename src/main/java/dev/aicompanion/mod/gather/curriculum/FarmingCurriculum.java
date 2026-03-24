package dev.aicompanion.mod.gather.curriculum;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class FarmingCurriculum {
    public enum FarmStage {
        WHEAT,
        DIVERSE_CROPS,
        IRRIGATION,
        AUTO_FARM,
        MULTI_LAYER
    }

    private FarmStage currentStage = FarmStage.WHEAT;
    private String lastAdvanceCode = "curriculum:farming:stage=wheat";

    public List<CurriculumGoal> goalsFor(FarmStage stage) {
        return switch (stage == null ? FarmStage.WHEAT : stage) {
            case WHEAT -> generateWheatStage();
            case DIVERSE_CROPS -> generateDiverseCropStage();
            case IRRIGATION -> generateIrrigationStage();
            case AUTO_FARM -> generateAutoFarmStage();
            case MULTI_LAYER -> generateMultiLayerStage();
        };
    }

    public List<CurriculumGoal> generateWheatStage() {
        return List.of(goal("farm_wheat_basics", SkillRegistry.SkillCategory.FARMING, 2, List.of(), List.of("wheat_farm_cycle")));
    }

    public List<CurriculumGoal> generateDiverseCropStage() {
        return List.of(
            goal("farm_potato", SkillRegistry.SkillCategory.FARMING, 3, List.of("wheat_farm_cycle"), List.of("potato_farm_cycle")),
            goal("farm_carrot", SkillRegistry.SkillCategory.FARMING, 3, List.of("wheat_farm_cycle"), List.of("carrot_farm_cycle")),
            goal("farm_melon_pumpkin", SkillRegistry.SkillCategory.FARMING, 4, List.of("wheat_farm_cycle"), List.of("melon_farm_cycle", "pumpkin_farm_cycle"))
        );
    }

    public List<CurriculumGoal> generateIrrigationStage() {
        return List.of(goal("farm_irrigation", SkillRegistry.SkillCategory.FARMING, 4, List.of("wheat_farm_cycle"), List.of("irrigation_coverage")));
    }

    public List<CurriculumGoal> generateAutoFarmStage() {
        return List.of(
            goal("farm_layout", SkillRegistry.SkillCategory.FARMING, 5, List.of("irrigation_coverage"), List.of("auto_farm_layout")),
            goal("farm_harvest_replant", SkillRegistry.SkillCategory.FARMING, 5, List.of("auto_farm_layout"), List.of("harvest_and_replant"))
        );
    }

    public List<CurriculumGoal> generateMultiLayerStage() {
        return List.of(goal("farm_multi_layer", SkillRegistry.SkillCategory.FARMING, 6, List.of("farm_expansion"), List.of("multi_layer_farm")));
    }

    public FarmStage detectCurrentStage(CompanionEntity companion) {
        Map<String, Integer> inventory = companion == null ? Map.of() : companion.getInventoryController().snapshotStoredItemCounts();
        FarmStage detected;
        if (inventory.getOrDefault("ladder", 0) > 0 && inventory.getOrDefault("water_bucket", 0) > 0) {
            detected = FarmStage.MULTI_LAYER;
        } else if (inventory.getOrDefault("hopper", 0) > 0 || inventory.getOrDefault("observer", 0) > 0) {
            detected = FarmStage.AUTO_FARM;
        } else if (inventory.getOrDefault("water_bucket", 0) > 0) {
            detected = FarmStage.IRRIGATION;
        } else if (inventory.getOrDefault("carrot", 0) > 0 || inventory.getOrDefault("potato", 0) > 0 || inventory.getOrDefault("melon_seeds", 0) > 0) {
            detected = FarmStage.DIVERSE_CROPS;
        } else {
            detected = FarmStage.WHEAT;
        }
        if (detected != this.currentStage) {
            this.lastAdvanceCode = "curriculum:farming:advance:from=" + normalize(this.currentStage) + ":to=" + normalize(detected);
            this.currentStage = detected;
        }
        return detected;
    }

    public Map<String, String> snapshot() {
        return Map.of(
            "farming_stage", normalize(this.currentStage),
            "farming_stage_event", this.lastAdvanceCode
        );
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("FarmingStage", this.currentStage.name());
        nbt.putString("FarmingStageEvent", this.lastAdvanceCode);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        try {
            this.currentStage = FarmStage.valueOf(nbt.getString("FarmingStage"));
        } catch (IllegalArgumentException ignored) {
            this.currentStage = FarmStage.WHEAT;
        }
        this.lastAdvanceCode = nbt.getString("FarmingStageEvent");
    }

    public FarmStage currentStage() {
        return this.currentStage;
    }

    private CurriculumGoal goal(String description, SkillRegistry.SkillCategory category, int difficulty, List<String> required, List<String> rewards) {
        return new CurriculumGoal(description, category, difficulty, required, rewards, CurriculumGoal.GoalStatus.PENDING);
    }

    private static String normalize(FarmStage stage) {
        return (stage == null ? FarmStage.WHEAT : stage).name().toLowerCase(Locale.ROOT);
    }
}
