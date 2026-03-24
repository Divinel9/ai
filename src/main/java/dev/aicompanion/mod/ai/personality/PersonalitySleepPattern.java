package dev.aicompanion.mod.ai.personality;

public final class PersonalitySleepPattern {
    public SleepPlan schedule(PersonalityType type, long worldTime, boolean safeShelter) {
        PersonalityType resolved = type == null ? PersonalityType.CAUTIOUS : type;
        long timeOfDay = worldTime % 24000L;
        boolean shouldRest = safeShelter && (timeOfDay >= 12500L || resolved == PersonalityType.CAUTIOUS && timeOfDay >= 11500L);
        String cadence = resolved == PersonalityType.BRAVE ? "late" : resolved == PersonalityType.CAUTIOUS ? "early" : "flexible";
        return new SleepPlan(shouldRest, cadence, timeOfDay);
    }

    public record SleepPlan(boolean shouldRest, String cadence, long timeOfDay) {
    }
}
