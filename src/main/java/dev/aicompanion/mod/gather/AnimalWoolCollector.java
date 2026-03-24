package dev.aicompanion.mod.gather;

final class AnimalWoolCollector {
    private final AnimalWoolScheduler animalWoolScheduler = new AnimalWoolScheduler();

    String emitCode(int sheepCount, long lastShearTick, long currentTick) {
        return this.animalWoolScheduler.emitCode(this.animalWoolScheduler.scheduleWoolCollection(sheepCount, lastShearTick, currentTick));
    }
}
