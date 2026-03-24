package dev.aicompanion.mod.task.learning;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class SkillUnlockNotifier {
    public static final int UNLOCK_NOTIFICATION_COOLDOWN = 600;
    private final PrerequisiteSkillChecker checker = new PrerequisiteSkillChecker();

    public Optional<String> checkUnlock(String skillName, Map<String, Integer> skillLevels) {
        if (skillName == null || skillName.isBlank() || skillLevels == null) {
            return Optional.empty();
        }
        List<String> missing = checker.checkPrerequisites(skillName, skillLevels);
        if (!missing.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of("learning:unlock:skill=" + normalize(skillName));
    }

    private static String normalize(String skillName) {
        return skillName == null ? "unknown" : skillName.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
