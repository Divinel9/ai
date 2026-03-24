package dev.aicompanion.mod.task.skill;

public interface SkillEmbedding {
    double[] embed(String description);

    double similarity(double[] left, double[] right);
}
