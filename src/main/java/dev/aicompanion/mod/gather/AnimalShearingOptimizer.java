package dev.aicompanion.mod.gather;

final class AnimalShearingOptimizer {
    private final AnimalWoolScheduler animalWoolScheduler = new AnimalWoolScheduler();

    String emitCode(int sheepCount, int woolReady, long lastShearTick, long currentTick) {
        return this.animalWoolScheduler.emitCode(this.animalWoolScheduler.scheduleWoolCollection(sheepCount, lastShearTick, currentTick))
            + ":wool=" + Math.max(0, woolReady);
    }
}
