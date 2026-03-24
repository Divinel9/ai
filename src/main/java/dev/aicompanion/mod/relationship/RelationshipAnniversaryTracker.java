package dev.aicompanion.mod.relationship;

public final class RelationshipAnniversaryTracker {
    public AnniversaryState track(long firstMetDay, long currentDay) {
        long daysKnown = Math.max(0L, currentDay - firstMetDay);
        boolean anniversary = daysKnown > 0L && daysKnown % 30L == 0L;
        return new AnniversaryState(daysKnown, anniversary, anniversary ? "anniversary" : "standard");
    }

    public record AnniversaryState(long daysKnown, boolean anniversary, String tag) {
    }
}
