package dev.aicompanion.mod.gather;

final class UtilityBeaconController {
    private final UtilityBeaconAdvisor utilityBeaconAdvisor = new UtilityBeaconAdvisor();

    String emitCode(int blocks, String effect) {
        return this.utilityBeaconAdvisor.emitCode(this.utilityBeaconAdvisor.adviseBeaconSetup(blocks, effect));
    }
}
