package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gift giving/receiving system.
 * Tracks gift history, values gifts based on rarity, increases trust on gift,
 * remembers favorite items, and returns status code responses.
 */
public final class GiftSystem {
    private static final int MAX_HISTORY = 50;
    private static final double RARE_VALUE = 5.0;
    private static final double UNCOMMON_VALUE = 3.0;
    private static final double COMMON_VALUE = 1.0;
    private static final double FOOD_BONUS = 1.5;

    private final Deque<GiftEntry> history = new ArrayDeque<>();
    private final Map<String, Integer> itemReceiveCount = new LinkedHashMap<>();
    private String favoriteItem = "";
    private int favoriteItemCount;

    public String onGiftReceived(RelationshipState state, String itemId, int count, boolean isRare, boolean isFood) {
        try {
            if (state == null || itemId == null || itemId.isBlank() || count <= 0) {
                return "gift:error:invalid_input";
            }
            double value = isRare ? RARE_VALUE : UNCOMMON_VALUE;
            if (isFood) {
                value += FOOD_BONUS;
            }
            value *= count;
            state.changeTrust(value);
            state.changeFamiliarity(value * 0.5);
            history.addLast(new GiftEntry(itemId, count, isRare, System.currentTimeMillis()));
            while (history.size() > MAX_HISTORY) {
                history.removeFirst();
            }
            int total = itemReceiveCount.merge(itemId, count, Integer::sum);
            if (total > favoriteItemCount) {
                favoriteItemCount = total;
                favoriteItem = itemId;
            }
            return "gift:received:item=" + itemId + ":count=" + count + ":value=" + String.format("%.1f", value);
        } catch (Exception e) {
            return "gift:error:" + e.getMessage();
        }
    }

    public String onGiftGiven(String itemId, int count) {
        try {
            if (itemId == null || itemId.isBlank() || count <= 0) {
                return "gift:give:error:invalid_input";
            }
            return "gift:given:item=" + itemId + ":count=" + count;
        } catch (Exception e) {
            return "gift:give:error:" + e.getMessage();
        }
    }

    public double evaluateGiftValue(String itemId, boolean isRare, boolean isFood) {
        try {
            double value = isRare ? RARE_VALUE : COMMON_VALUE;
            if (isFood) {
                value += FOOD_BONUS;
            }
            return value;
        } catch (Exception e) {
            return COMMON_VALUE;
        }
    }

    public String favoriteItem() {
        return favoriteItem;
    }

    public int giftCount() {
        return history.size();
    }

    public List<GiftEntry> recentGifts(int count) {
        try {
            List<GiftEntry> all = List.copyOf(history);
            int start = Math.max(0, all.size() - count);
            return all.subList(start, all.size());
        } catch (Exception e) {
            return List.of();
        }
    }

    public String statusCode() {
        return "gift:history=" + history.size() + ":favorite=" + favoriteItem;
    }

    public record GiftEntry(String itemId, int count, boolean rare, long timestamp) {}
}
