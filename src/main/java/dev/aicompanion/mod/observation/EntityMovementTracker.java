package dev.aicompanion.mod.observation;

import java.util.List;

public record EntityMovementTracker(int trackedEntities, int movingEntities, int averageSpeed, int fleeingEntities) {
    public static EntityMovementTracker track(List<Integer> speedSamples, int fleeingEntities) {
        List<Integer> safeSamples = speedSamples == null ? List.of() : List.copyOf(speedSamples);
        int moving = (int) safeSamples.stream().filter(speed -> speed != null && speed > 0).count();
        return new EntityMovementTracker(safeSamples.size(), moving, ObservationRound2Support.average(safeSamples), Math.max(0, fleeingEntities));
    }

    public String statusCode() {
        return "observation:entity_movement:tracked=" + this.trackedEntities + ":moving=" + this.movingEntities + ":avg_speed=" + this.averageSpeed + ":fleeing=" + this.fleeingEntities;
    }

    public String summary() {
        return "tracked=" + this.trackedEntities + ",moving=" + this.movingEntities + ",avg_speed=" + this.averageSpeed;
    }
}
