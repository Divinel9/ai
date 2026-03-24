package dev.aicompanion.mod.gather;

final class FarmingNetherWartController {
    private final NetherWartFarmingSpecialist netherWartFarmingSpecialist = new NetherWartFarmingSpecialist();

    String emitCode(int soulSand, int wart, int reserve) {
        return this.netherWartFarmingSpecialist.emitCode(soulSand, wart) + ":reserve=" + Math.max(0, reserve);
    }
}
