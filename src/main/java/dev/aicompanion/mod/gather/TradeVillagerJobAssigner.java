package dev.aicompanion.mod.gather;

final class TradeVillagerJobAssigner {
    private final TradeProfessionCatalog tradeProfessionCatalog = new TradeProfessionCatalog();

    String emitCode(String profession) {
        return "trade:job_assign:profession=" + (profession == null || profession.isBlank() ? "villager" : profession.toLowerCase(java.util.Locale.ROOT))
            + ":catalog=" + this.tradeProfessionCatalog.emitCode(profession);
    }
}
