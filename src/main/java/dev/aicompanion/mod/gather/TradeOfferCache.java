package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class TradeOfferCache {
    static final long CACHE_EXPIRY_TICKS = 24000L;

    record CachedOffer(String villagerId, String itemType, int price, long tick) {}

    private final Map<String, CachedOffer> offers = new HashMap<>();

    void cacheOffer(String villagerId, String itemType, int price, long tick) {
        CachedOffer offer = new CachedOffer(normalize(villagerId), normalize(itemType), Math.max(0, price), Math.max(0L, tick));
        this.offers.put(key(offer.villagerId(), offer.itemType()), offer);
    }

    CachedOffer getCachedOffer(String villagerId, String itemType) {
        return this.offers.get(key(normalize(villagerId), normalize(itemType)));
    }

    boolean isFresh(CachedOffer offer, long currentTick) {
        return offer != null && Math.max(0L, currentTick) - offer.tick() <= CACHE_EXPIRY_TICKS;
    }

    String emitCode(CachedOffer offer) {
        CachedOffer safeOffer = offer == null ? new CachedOffer("none", "none", 0, 0L) : offer;
        return "trade:offer_cache:merchant="
            + safeOffer.villagerId()
            + ":item="
            + safeOffer.itemType()
            + ":price="
            + safeOffer.price()
            + ":tick="
            + safeOffer.tick();
    }

    private String key(String villagerId, String itemType) {
        return villagerId + "|" + itemType;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(Locale.ROOT);
    }
}
