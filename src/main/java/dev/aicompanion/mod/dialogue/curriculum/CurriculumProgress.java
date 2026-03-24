package dev.aicompanion.mod.dialogue.curriculum;

import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class CurriculumProgress {
    private final Map<SkillCategory, Integer> completedCounts = new EnumMap<>(SkillCategory.class);
    private final Map<SkillCategory, Integer> totalCounts = new EnumMap<>(SkillCategory.class);
    private final List<String> completedObjectives = new ArrayList<>();
    private final List<String> failureRecords = new ArrayList<>();

    public void setTotals(SkillCategory category, int total) {
        if (category != null) {
            this.totalCounts.put(category, Math.max(1, total));
        }
    }

    public void markCompleted(LearningObjective objective) {
        if (objective == null || objective.name().isBlank()) {
            return;
        }
        if (!this.completedObjectives.contains(objective.name())) {
            this.completedObjectives.add(objective.name());
            this.completedCounts.merge(objective.category(), 1, Integer::sum);
        }
    }

    public void recordFailure(String objectiveName) {
        if (objectiveName != null && !objectiveName.isBlank()) {
            this.failureRecords.add(objectiveName);
            while (this.failureRecords.size() > 64) {
                this.failureRecords.remove(0);
            }
        }
    }

    public double percent(SkillCategory category) {
        int total = this.totalCounts.getOrDefault(category, 1);
        int completed = this.completedCounts.getOrDefault(category, 0);
        return Math.max(0.0D, Math.min(1.0D, (double) completed / (double) total));
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        for (SkillCategory category : SkillCategory.values()) {
            nbt.putInt(category.name() + "_Completed", this.completedCounts.getOrDefault(category, 0));
            nbt.putInt(category.name() + "_Total", this.totalCounts.getOrDefault(category, 1));
        }
        NbtList completed = new NbtList();
        this.completedObjectives.forEach(entry -> completed.add(NbtString.of(entry)));
        nbt.put("CompletedObjectives", completed);
        NbtList failures = new NbtList();
        this.failureRecords.forEach(entry -> failures.add(NbtString.of(entry)));
        nbt.put("FailureRecords", failures);
        return nbt;
    }

    public static CurriculumProgress fromNbt(NbtCompound nbt) {
        CurriculumProgress progress = new CurriculumProgress();
        if (nbt == null) {
            return progress;
        }
        for (SkillCategory category : SkillCategory.values()) {
            progress.completedCounts.put(category, nbt.getInt(category.name() + "_Completed"));
            progress.totalCounts.put(category, Math.max(1, nbt.getInt(category.name() + "_Total")));
        }
        NbtList completed = nbt.getList("CompletedObjectives", NbtElement.STRING_TYPE);
        for (int i = 0; i < completed.size(); i++) {
            progress.completedObjectives.add(completed.getString(i));
        }
        NbtList failures = nbt.getList("FailureRecords", NbtElement.STRING_TYPE);
        for (int i = 0; i < failures.size(); i++) {
            progress.failureRecords.add(failures.getString(i));
        }
        return progress;
    }
}
