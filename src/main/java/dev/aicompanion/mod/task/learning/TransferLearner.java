package dev.aicompanion.mod.task.learning;

public final class TransferLearner {
    public double transferScore(String sourceTask, String targetTask, TaskSuccessTracker tracker) {
        if (sourceTask == null || targetTask == null || tracker == null) {
            return 0.0D;
        }
        String sourcePrefix = category(sourceTask);
        String targetPrefix = category(targetTask);
        return sourcePrefix.equals(targetPrefix) ? tracker.getSuccessRate(sourceTask) : 0.0D;
    }

    private String category(String taskType) {
        int index = taskType.indexOf('_');
        return index < 0 ? taskType : taskType.substring(0, index);
    }

    public boolean canTransfer(String sourceSkill, String targetSkill) {
        return getSimilarity(sourceSkill, targetSkill) >= 0.5D;
    }

    public double transfer(String source, String target, double sourceAccuracy) {
        if (!canTransfer(source, target)) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, sourceAccuracy * 0.5D));
    }

    public double getSimilarity(String skillA, String skillB) {
        if (skillA == null || skillB == null || skillA.isBlank() || skillB.isBlank()) {
            return 0.0D;
        }
        if (skillA.equalsIgnoreCase(skillB)) {
            return 1.0D;
        }
        String categoryA = category(skillA);
        String categoryB = category(skillB);
        if (categoryA.equalsIgnoreCase(categoryB)) {
            return 0.8D;
        }
        if (("mine".equalsIgnoreCase(categoryA) && "dig".equalsIgnoreCase(categoryB))
            || ("dig".equalsIgnoreCase(categoryA) && "mine".equalsIgnoreCase(categoryB))
            || ("combat".equalsIgnoreCase(categoryA) && "defense".equalsIgnoreCase(categoryB))
            || ("defense".equalsIgnoreCase(categoryA) && "combat".equalsIgnoreCase(categoryB))) {
            return 0.6D;
        }
        return 0.0D;
    }
}
