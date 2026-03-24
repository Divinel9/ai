package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class TradeLocationRegistry {
    static final int MAX_REGISTERED_LOCATIONS = 50;
    static final long LOCATION_EXPIRY_TICKS = 144000L;

    record VillagerInfo(BlockPos pos, String profession, int level, long lastSeenTick) {}

    private final Map<String, VillagerInfo> tradePosts = new HashMap<>();

    void registerTradePost(BlockPos pos, String villageName) {
        if (pos == null) {
            return;
        }
        registerVillager(villageName, pos, villageName, 1, 0L);
    }

    void registerVillager(String villagerId, BlockPos pos, String profession, int level, long tick) {
        if (villagerId == null || villagerId.isBlank() || pos == null) {
            return;
        }
        if (this.tradePosts.size() >= MAX_REGISTERED_LOCATIONS && !this.tradePosts.containsKey(normalize(villagerId))) {
            String oldest = this.tradePosts.entrySet().stream()
                .min(java.util.Comparator.comparingLong(entry -> entry.getValue().lastSeenTick()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest != null) {
                this.tradePosts.remove(oldest);
            }
        }
        this.tradePosts.put(
            normalize(villagerId),
            new VillagerInfo(pos.toImmutable(), normalize(profession), Math.max(1, level), Math.max(0L, tick))
        );
    }

    VillagerInfo get(String villagerId) {
        return this.tradePosts.get(normalize(villagerId));
    }

    String emitCode(String villageName) {
        VillagerInfo info = this.tradePosts.get(normalize(villageName));
        if (info == null) {
            return "trade:post:village=" + normalize(villageName) + ":pos=none";
        }
        BlockPos pos = info.pos();
        return "trade:post:village=" + normalize(villageName)
            + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
