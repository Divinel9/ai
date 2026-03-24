package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.item.ItemStack;
import dev.aicompanion.mod.AiCompanionMod;

public final class GiftMemory {
    private static final String GIFT_MEMORY_KEY = "gift_memory";
    static final int MAX_GIFT_RECORDS = 20;
    static final double GIFT_RARE_TRUST_BONUS = 5.0D;
    static final double GIFT_COMMON_TRUST_BONUS = 1.0D;
    static final double GIFT_FOOD_TRUST_BONUS = 2.0D;
    static final int MAX_GIFT_HISTORY = 50;

    private final ConcurrentMap<String, Deque<Double>> giftReactionHistory = new ConcurrentHashMap<>();

    private final ConcurrentMap<UUID, Deque<GiftRecord>> giftsByPlayer = new ConcurrentHashMap<>();

    public void recordGift(UUID playerUuid, String canonicalItemId, int count, long gameTick) {
        if (playerUuid == null || canonicalItemId == null || canonicalItemId.isBlank() || count <= 0) {
            return;
        }
        Deque<GiftRecord> gifts = this.giftsByPlayer.computeIfAbsent(playerUuid, ignored -> new ArrayDeque<>());
        gifts.addLast(new GiftRecord(canonicalItemId, count, gameTick));
        while (gifts.size() > MAX_GIFT_RECORDS) {
            gifts.removeFirst();
        }
    }

    public List<GiftRecord> getGifts(UUID playerUuid) {
        Deque<GiftRecord> gifts = this.giftsByPlayer.get(playerUuid);
        return gifts == null ? List.of() : List.copyOf(gifts);
    }

    public boolean hasReceivedGift(UUID playerUuid, String canonicalItemId) {
        return getGifts(playerUuid).stream().anyMatch(gift -> gift.canonicalItemId().equals(canonicalItemId));
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound root = new NbtCompound();
        this.giftsByPlayer.forEach((playerUuid, gifts) -> {
            NbtCompound playerTag = new NbtCompound();
            int index = 0;
            for (GiftRecord gift : gifts) {
                NbtCompound giftTag = new NbtCompound();
                giftTag.putString("item", gift.canonicalItemId());
                giftTag.putInt("count", gift.count());
                giftTag.putLong("tick", gift.gameTick());
                playerTag.put("gift_" + index++, giftTag);
            }
            root.put(playerUuid.toString(), playerTag);
        });
        nbt.put(GIFT_MEMORY_KEY, root);
    }

    public void readNbt(NbtCompound nbt) {
        this.giftsByPlayer.clear();
        if (nbt == null || !nbt.contains(GIFT_MEMORY_KEY)) {
            return;
        }
        NbtCompound root = nbt.getCompound(GIFT_MEMORY_KEY);
        for (String playerKey : root.getKeys()) {
            try {
                UUID playerUuid = UUID.fromString(playerKey);
                Deque<GiftRecord> gifts = new ArrayDeque<>();
                NbtCompound playerTag = root.getCompound(playerKey);
                for (String giftKey : playerTag.getKeys()) {
                    NbtCompound giftTag = playerTag.getCompound(giftKey);
                    gifts.addLast(new GiftRecord(giftTag.getString("item"), giftTag.getInt("count"), giftTag.getLong("tick")));
                }
                this.giftsByPlayer.put(playerUuid, gifts);
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in gift memory NBT: {}", playerKey, exception);
            }
        }
    }

    public record GiftRecord(String canonicalItemId, int count, long gameTick) {
    }

    public double processGift(ItemStack gift, RelationshipState state) {
        if (gift == null || gift.isEmpty() || state == null) {
            return 0.0D;
        }
        double trustBonus = resolveGiftBonus(gift);
        state.changeTrust(trustBonus);
        state.changeFamiliarity(Math.max(1.0D, trustBonus * 0.5D));
        state.recordGiftPreference(canonicalGiftId(gift), trustBonus);
        return trustBonus;
    }

    public void recordGiftPreference(String itemType, double reactionScore) {
        if (itemType == null || itemType.isBlank()) {
            return;
        }
        Deque<Double> history = this.giftReactionHistory.computeIfAbsent(itemType, ignored -> new ArrayDeque<>());
        history.addLast(reactionScore);
        while (history.size() > MAX_GIFT_HISTORY) {
            history.removeFirst();
        }
    }

    public double getAverageGiftPreference(String itemType) {
        Deque<Double> history = this.giftReactionHistory.get(itemType);
        return history == null || history.isEmpty()
            ? 0.0D
            : history.stream().mapToDouble(Double::doubleValue).average().orElse(0.0D);
    }

    private double resolveGiftBonus(ItemStack gift) {
        if (gift.getMaxCount() == 1) {
            return GIFT_RARE_TRUST_BONUS;
        }
        String canonicalId = canonicalGiftId(gift);
        if (canonicalId.contains("bread") || canonicalId.contains("apple") || canonicalId.contains("food")) {
            return GIFT_FOOD_TRUST_BONUS;
        }
        return GIFT_COMMON_TRUST_BONUS;
    }

    private String canonicalGiftId(ItemStack gift) {
        return gift.getItem().toString().toLowerCase(Locale.ROOT);
    }
}
