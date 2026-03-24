package dev.aicompanion.mod.task.goal;

public enum GoalPriority {
    SURVIVAL(0),
    RESOURCE(1),
    BUILDING(2),
    EXPLORATION(3);

    private final int level;

    GoalPriority(int level) {
        this.level = level;
    }

    public int level() {
        return this.level;
    }

    public static double calculate(String goalType, double urgency, double importance, double feasibility) {
        double typeBias = "survival".equalsIgnoreCase(goalType) ? 0.2D : "building".equalsIgnoreCase(goalType) ? 0.1D : 0.0D;
        return Math.max(0.0D, Math.min(1.0D,
            (Math.max(0.0D, Math.min(1.0D, urgency)) * 0.45D)
                + (Math.max(0.0D, Math.min(1.0D, importance)) * 0.35D)
                + (Math.max(0.0D, Math.min(1.0D, feasibility)) * 0.20D)
                + typeBias));
    }

    public static int compare(double priorityA, double priorityB) {
        return Double.compare(priorityA, priorityB);
    }

    public static String getCategory(double priority) {
        if (priority >= 0.85D) {
            return "CRITICAL";
        }
        if (priority >= 0.65D) {
            return "HIGH";
        }
        if (priority >= 0.35D) {
            return "MEDIUM";
        }
        return "LOW";
    }

    public static boolean shouldDefer(double priority, double currentWorkload) {
        return priority < 0.4D && currentWorkload > 0.7D;
    }
}
