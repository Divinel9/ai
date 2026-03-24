package dev.aicompanion.mod.task.learning;

public final class LearningResetOption {
    public static final boolean RESET_CONFIRMATION_REQUIRED = true;

    public void resetSkill(String skillName, LearningEngine engine) {
        if (engine == null || skillName == null || skillName.isBlank()) {
            return;
        }
        String normalized = skillName.trim();
        engine.successTracker().resetAction(normalized);
        engine.resetSkillState(normalized);
    }

    public void resetAll(LearningEngine engine) {
        if (engine == null) {
            return;
        }
        engine.successTracker().resetAll();
        engine.resetExperienceState(true);
    }
}
