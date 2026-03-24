package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class TradeMerchantIdRegistry {
    record MerchantRecord(String merchantId, String type, BlockPos location) {}

    private final Map<String, MerchantRecord> merchantsById = new LinkedHashMap<>();

    String idFor(String profession, BlockPos pos) {
        BlockPos normalizedPos = pos == null ? BlockPos.ORIGIN : pos;
        return normalize(profession) + "_" + normalizedPos.getX() + "_" + normalizedPos.getY() + "_" + normalizedPos.getZ();
    }

    void register(String merchantId, String type, BlockPos location) {
        String id = normalize(merchantId);
        merchantsById.put(id, new MerchantRecord(id, normalize(type), location == null ? BlockPos.ORIGIN : location));
    }

    MerchantRecord getMerchant(String id) {
        return merchantsById.get(normalize(id));
    }

    List<String> getMerchantsByType(String type) {
        String normalizedType = normalize(type);
        return merchantsById.values().stream()
            .filter(record -> record.type().equals(normalizedType))
            .map(MerchantRecord::merchantId)
            .toList();
    }

    int getCount() {
        return merchantsById.size();
    }

    boolean remove(String id) {
        return merchantsById.remove(normalize(id)) != null;
    }

    String emitCode(int registered, String type) {
        return "trade:merchant_registry:count=" + Math.max(0, registered) + ":type=" + normalize(type);
    }

    String emitCode(String merchantId) {
        return "trade:merchant_id:value=" + normalize(merchantId);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
