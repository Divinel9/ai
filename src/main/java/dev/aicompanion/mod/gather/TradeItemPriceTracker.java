package dev.aicompanion.mod.gather;

final class TradeItemPriceTracker {
    private final TradeSupplyDemandTracker tradeSupplyDemandTracker = new TradeSupplyDemandTracker();

    String emitCode(String itemType, int supply, int demand, double basePrice) {
        this.tradeSupplyDemandTracker.trackSupply(itemType, supply);
        this.tradeSupplyDemandTracker.trackDemand(itemType, demand);
        double price = basePrice * this.tradeSupplyDemandTracker.priceModifier(itemType);
        return "trade:price_track:item=" + (itemType == null || itemType.isBlank() ? "item" : itemType.toLowerCase(java.util.Locale.ROOT))
            + ":price=" + String.format(java.util.Locale.ROOT, "%.2f", price)
            + ":modifier=" + String.format(java.util.Locale.ROOT, "%.2f", this.tradeSupplyDemandTracker.priceModifier(itemType));
    }
}
