package dev.aicompanion.mod.gather;

final class FarmingKelpController {
    private final KelpFarmSystem kelpFarmSystem = new KelpFarmSystem();

    String emitCode(int waterDepth, int harvest, int chests) {
        return this.kelpFarmSystem.emitCode(waterDepth, harvest) + ":storage=" + Math.max(0, chests);
    }
}
