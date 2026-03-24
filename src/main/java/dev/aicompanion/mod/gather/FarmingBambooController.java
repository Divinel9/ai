package dev.aicompanion.mod.gather;

final class FarmingBambooController {
    String emitCode(int stalks, int scaffoldNeed) {
        return "farm:bamboo:stalks=" + Math.max(0, stalks) + ":scaffolding_need=" + Math.max(0, scaffoldNeed);
    }
}
