package dev.aicompanion.mod.gather;

final class AnimalMilkCollector {
    private final AnimalMilkScheduler animalMilkScheduler = new AnimalMilkScheduler();

    String emitCode(int cowCount, long lastMilkTick, long currentTick) {
        return this.animalMilkScheduler.emitCode(this.animalMilkScheduler.scheduleMilkCollection(cowCount, lastMilkTick, currentTick));
    }
}
