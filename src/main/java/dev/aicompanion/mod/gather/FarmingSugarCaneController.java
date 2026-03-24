package dev.aicompanion.mod.gather;

final class FarmingSugarCaneController {
    private final SugarCaneFarmingSpecialist sugarCaneFarmingSpecialist = new SugarCaneFarmingSpecialist();

    String emitCode(int stacked, int waterEdges, int reserve) {
        return this.sugarCaneFarmingSpecialist.emitCode(stacked, waterEdges) + ":reserve=" + Math.max(0, reserve);
    }
}
