package dev.aicompanion.mod.ai;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Surprise the player with gifts: collected rare items, crafted items,
 * flowers on milestone days.
 */
public final class SurpriseGiftController {
    private static final int GIFT_COOLDOWN = 12000; // 10 minutes
    private static final int MAX_GIFT_INVENTORY = 10;

    private final Deque<String> collectedGifts = new ArrayDeque<>();
    private int cooldown;
    private int totalGiftsGiven;

    public String collectForGift(String itemId) {
        try {
            if (itemId == null || itemId.isBlank()) return "surprise:error:no_item";
            collectedGifts.addLast(itemId);
            while (collectedGifts.size() > MAX_GIFT_INVENTORY) {
                collectedGifts.removeFirst();
            }
            return "surprise:collected:" + itemId;
        } catch (Exception e) {
            return "surprise:error:" + e.getMessage();
        }
    }

    public String tryGiveGift() {
        try {
            if (cooldown > 0) return "surprise:cooldown:" + cooldown;
            if (collectedGifts.isEmpty()) return "surprise:no_gifts";
            String gift = collectedGifts.removeFirst();
            totalGiftsGiven++;
            cooldown = GIFT_COOLDOWN;
            return "surprise:give:" + gift + ":total=" + totalGiftsGiven;
        } catch (Exception e) {
            return "surprise:error:" + e.getMessage();
        }
    }

    public String giveMilestoneFlower(String milestoneName) {
        try {
            if (cooldown > 0) return "surprise:cooldown:" + cooldown;
            totalGiftsGiven++;
            cooldown = GIFT_COOLDOWN;
            return "surprise:milestone_flower:" + milestoneName;
        } catch (Exception e) {
            return "surprise:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurpriseGiftController] Swallowed exception", ignored);
        }
    }

    public int collectedCount() {
        return collectedGifts.size();
    }

    public int totalGiftsGiven() {
        return totalGiftsGiven;
    }

    public List<String> pendingGifts() {
        return List.copyOf(collectedGifts);
    }

    public String statusCode() {
        return "surprise:collected=" + collectedGifts.size()
            + ":given=" + totalGiftsGiven + ":cooldown=" + cooldown;
    }
}
