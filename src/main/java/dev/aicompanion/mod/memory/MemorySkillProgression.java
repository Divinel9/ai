package dev.aicompanion.mod.memory;

public final class MemorySkillProgression {
    public SkillReport build(MemorySystem memorySystem, long currentTick) {
        if (memorySystem == null) {
            return new SkillReport("none", "none", "none", "memory:skill_progress:library=none:curriculum=none:codegen=none");
        }
        String library = normalize(memorySystem.getSkillLibraryReport());
        String curriculum = normalize(memorySystem.getCurriculumReport("general", currentTick));
        String codegen = normalize(memorySystem.getGeneratedCodeReport());
        String statusCode = "memory:skill_progress:library=" + library
            + ":curriculum=" + curriculum
            + ":codegen=" + codegen;
        return new SkillReport(library, curriculum, codegen, statusCode);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.replace(':', '_');
    }

    public record SkillReport(String library, String curriculum, String codegen, String statusCode) {
        public SkillReport {
            library = library == null || library.isBlank() ? "none" : library;
            curriculum = curriculum == null || curriculum.isBlank() ? "none" : curriculum;
            codegen = codegen == null || codegen.isBlank() ? "none" : codegen;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:skill_progress:library=none:curriculum=none:codegen=none"
                : statusCode;
        }
    }
}
