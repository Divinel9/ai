package dev.aicompanion.mod.dialogue.codegen;

import java.util.List;

public record GeneratedCode(
    String sourceCode,
    String methodName,
    List<String> requiredItems,
    List<String> requiredTools,
    boolean validated
) {
    public GeneratedCode {
        sourceCode = sourceCode == null ? "" : sourceCode;
        methodName = methodName == null || methodName.isBlank() ? "execute" : methodName;
        requiredItems = requiredItems == null ? List.of() : List.copyOf(requiredItems);
        requiredTools = requiredTools == null ? List.of() : List.copyOf(requiredTools);
    }
}
