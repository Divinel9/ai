package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class GiftSystemTest {

    static final class GiftSystem {
        record GiftRecord(String item, int value, long tick) {}

        private final List<GiftRecord> history = new ArrayList<>();
        private final Map<String, Integer> itemValues = new HashMap<>();
        private long lastGiftTick = -10000L;
        private static final long GIFT_COOLDOWN = 6000L;

        GiftSystem() {
            itemValues.put("diamond", 100);
            itemValues.put("iron_ingot", 20);
            itemValues.put("bread", 5);
            itemValues.put("golden_apple", 80);
        }

        int valueOf(String item) {
            return itemValues.getOrDefault(item, 1);
        }

        boolean canGive(long currentTick) {
            return currentTick - lastGiftTick >= GIFT_COOLDOWN;
        }

        boolean giveGift(String item, long currentTick) {
            if (!canGive(currentTick)) return false;
            int value = valueOf(item);
            history.add(new GiftRecord(item, value, currentTick));
            lastGiftTick = currentTick;
            return true;
        }

        int totalGiftValue() {
            return history.stream().mapToInt(GiftRecord::value).sum();
        }

        int giftCount() { return history.size(); }
    }

    @Test
    void giftGivingAndValueTracking() {
        GiftSystem system = new GiftSystem();

        assertTrue(system.giveGift("diamond", 0L));
        assertEquals(100, system.totalGiftValue());
        assertEquals(1, system.giftCount());
    }

    @Test
    void giftCooldownPreventsSpamming() {
        GiftSystem system = new GiftSystem();

        assertTrue(system.giveGift("bread", 0L));
        assertFalse(system.giveGift("bread", 1000L));
        assertTrue(system.giveGift("iron_ingot", 7000L));
        assertEquals(25, system.totalGiftValue());
    }

    @Test
    void unknownItemsHaveMinimalValue() {
        GiftSystem system = new GiftSystem();
        assertEquals(1, system.valueOf("dirt"));
        assertEquals(100, system.valueOf("diamond"));
    }
}
