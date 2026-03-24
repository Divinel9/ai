package dev.aicompanion.mod.relationship;

public final class GiftAppreciator {
    private final GiftSystem giftSystem = new GiftSystem();

    public Appreciation appreciate(String itemId, int count, boolean rare, boolean food) {
        double value = this.giftSystem.evaluateGiftValue(itemId, rare, food) * Math.max(1, count);
        String band = value >= 10.0D ? "cherished" : value >= 4.0D ? "warm" : "polite";
        return new Appreciation(itemId == null ? "gift" : itemId, value, band);
    }

    public record Appreciation(String itemId, double value, String band) {
    }
}
