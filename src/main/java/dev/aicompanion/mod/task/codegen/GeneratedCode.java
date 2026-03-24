package dev.aicompanion.mod.task.codegen;

public record GeneratedCode(
    String code,
    String taskDescription,
    String model,
    int tokensUsed,
    double cost,
    long generatedAt,
    boolean validated
) {
    public GeneratedCode {
        code = code == null ? "" : code;
        taskDescription = taskDescription == null ? "" : taskDescription.trim();
        model = model == null ? "" : model.trim();
        tokensUsed = Math.max(0, tokensUsed);
        cost = Math.max(0.0D, cost);
        generatedAt = Math.max(0L, generatedAt);
    }
}
