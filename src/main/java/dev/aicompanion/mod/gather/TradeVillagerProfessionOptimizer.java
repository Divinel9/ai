package dev.aicompanion.mod.gather;

final class TradeVillagerProfessionOptimizer {
    String emitCode(String profession, int stock, boolean workstationReady) {
        return "trade:profession_optimize:profession=" + GatherStringSupport.normalize(profession, "farmer")
            + ":stock=" + Math.max(0, stock)
            + ":workstation=" + workstationReady
            + ":action=" + (workstationReady ? "trade" : "assign");
    }
}
