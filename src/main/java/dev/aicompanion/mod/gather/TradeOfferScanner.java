package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.village.TradeOffer;

final class TradeOfferScanner {
    static final double SCAN_RANGE = 5.0D;
    static final int OFFER_CACHE_TTL = 200;
    static final int MAX_OFFERS_PER_VILLAGER = 8;
    static final int OFFER_CACHE_DURATION_TICKS = 12000;

    private final Map<String, List<TradeOffer>> cachedOffers = new HashMap<>();
    private final Map<String, Long> cacheExpiryByMerchant = new HashMap<>();

    List<TradeOffer> scanOffers(String merchantId, List<TradeOffer> offers) {
        List<TradeOffer> scanned = offers == null ? List.of() : List.copyOf(offers.stream().limit(MAX_OFFERS_PER_VILLAGER).toList());
        this.cachedOffers.put(normalize(merchantId), scanned);
        return scanned;
    }

    List<Map<String, Object>> scan(List<Map<String, Object>> offers) {
        return offers == null ? List.of() : offers.stream()
            .filter(offer -> offer != null && !offer.isEmpty())
            .map(Map::copyOf)
            .toList();
    }

    Map<String, Object> findBestOffer(List<Map<String, Object>> offers, String desiredItem) {
        String normalizedItem = normalize(desiredItem);
        return scan(offers).stream()
            .filter(offer -> normalizedItem.equals(normalize((String) offer.get("item"))))
            .min(java.util.Comparator.comparingInt(offer -> getInt(offer.get("price")) - getInt(offer.getOrDefault("stock", 0))))
            .orElse(Map.of());
    }

    int getOfferCount(List<Map<String, Object>> offers) {
        return scan(offers).size();
    }

    boolean hasDesiredItem(List<Map<String, Object>> offers, String item) {
        String normalizedItem = normalize(item);
        return scan(offers).stream()
            .anyMatch(offer -> normalizedItem.equals(normalize((String) offer.get("item"))));
    }

    String emitCode(int offers, String bestItem) {
        return "trade:scan:offers=" + Math.max(0, offers) + ":best=" + normalize(bestItem);
    }

    List<TradeOffer> scanVillagerOffers(String villagerId, ServerWorld world) {
        if (world == null) {
            return List.of();
        }
        String normalizedId = normalize(villagerId);
        long now = world.getTime();
        if (cacheExpiryByMerchant.getOrDefault(normalizedId, Long.MIN_VALUE) >= now) {
            return cachedOffers.getOrDefault(normalizedId, List.of());
        }
        BlockPos origin = world.getSpawnPos();
        List<TradeOffer> scanned = world.getEntitiesByClass(
                VillagerEntity.class,
                new Box(origin).expand(128.0D),
                VillagerEntity::isAlive
            ).stream()
            .filter(villager -> matchesVillager(normalizedId, villager))
            .flatMap(villager -> villager.getOffers().stream())
            .collect(Collectors.toList());
        this.cachedOffers.put(normalizedId, scanned);
        this.cacheExpiryByMerchant.put(normalizedId, now + OFFER_CACHE_DURATION_TICKS);
        return List.copyOf(scanned);
    }

    String emitCode(String merchantId, int offerCount) {
        return "trade:scan:merchant=" + normalize(merchantId) + ":offers=" + Math.max(0, offerCount);
    }

    private boolean matchesVillager(String normalizedId, VillagerEntity villager) {
        if (normalizedId.equals(villager.getUuidAsString().toLowerCase(Locale.ROOT))) {
            return true;
        }
        if (villager.getName() != null && normalizedId.equals(villager.getName().getString().toLowerCase(Locale.ROOT))) {
            return true;
        }
        return normalizedId.equals(villager.getVillagerData().getProfession().toString().toLowerCase(Locale.ROOT));
    }

    private int getInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
