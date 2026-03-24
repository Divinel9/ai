package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeNegotiationSimulator {
    static final double HERO_DISCOUNT_RATE = 0.3D;

    int simulateNegotiation(String villagerId, String itemType, int desiredPrice) {
        int base = Math.max(0, desiredPrice);
        int discount = "hero".equalsIgnoreCase(villagerId) ? (int) Math.floor(base * HERO_DISCOUNT_RATE) : Math.max(1, base / 10);
        return Math.max(0, base - discount);
    }

    String emitCode(String villagerId, String itemType, int negotiatedPrice) {
        return "trade:negotiation:villager=" + normalize(villagerId)
            + ":item=" + normalize(itemType)
            + ":price=" + Math.max(0, negotiatedPrice);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
