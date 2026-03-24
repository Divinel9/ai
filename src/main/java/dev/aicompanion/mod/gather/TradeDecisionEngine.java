package dev.aicompanion.mod.gather;

import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;

final class TradeDecisionEngine {
    static final double MIN_PROFIT_MARGIN = 0.1D;
    static final double NEED_PRIORITY_BOOST = 0.5D;
    static final int BULK_DISCOUNT_THRESHOLD = 3;
    static final double MIN_PROFIT_RATIO = 1.1D;

    record Decision(String action, double confidence) {}

    Decision decide(boolean hasSafeOffer, boolean hasRareOffer, int balance, int cooldownRemaining) {
        if (cooldownRemaining > 0) {
            return new Decision("wait", 0.70D);
        }
        if (hasRareOffer && balance >= 12) {
            return new Decision("buy_rare", 0.92D);
        }
        if (hasSafeOffer && balance >= 0) {
            return new Decision("trade_now", 0.81D);
        }
        return new Decision("scan_more", 0.55D);
    }

    Decision decideTrade(double profitMargin, boolean neededItem, boolean rareItem, int stock, int balance) {
        double confidence = Math.max(0.0D, profitMargin);
        if (neededItem) {
            confidence += NEED_PRIORITY_BOOST;
        }
        if (rareItem) {
            confidence += 0.25D;
        }
        if (stock >= BULK_DISCOUNT_THRESHOLD) {
            confidence += 0.1D;
        }
        if (profitMargin < MIN_PROFIT_MARGIN && !neededItem && !rareItem) {
            return new Decision("hold", Math.min(1.0D, confidence));
        }
        if (balance <= 0) {
            return new Decision("farm_emeralds", Math.min(1.0D, confidence));
        }
        return new Decision(stock >= BULK_DISCOUNT_THRESHOLD ? "bulk_trade" : "trade_now", Math.min(1.0D, confidence));
    }

    String emitCode(Decision decision) {
        Decision normalized = decision == null ? new Decision("scan_more", 0.0D) : decision;
        return "trade:decision:action=" + normalized.action()
            + ":confidence=" + String.format(java.util.Locale.ROOT, "%.2f", normalized.confidence());
    }

    TradeOffer selectBestOffer(TradeOfferList offers, SimpleInventory inventory) {
        if (offers == null || offers.isEmpty()) {
            return null;
        }
        TradeOffer bestOffer = null;
        double bestRatio = 0.0D;
        for (TradeOffer offer : offers) {
            if (offer == null || offer.isDisabled() || !hasTradeInputItems(offer, inventory)) {
                continue;
            }
            double ratio = profitRatio(offer);
            if (ratio < MIN_PROFIT_RATIO) {
                continue;
            }
            if (bestOffer == null || ratio > bestRatio) {
                bestOffer = offer;
                bestRatio = ratio;
            }
        }
        return bestOffer;
    }

    TradeOffer selectBestOffer(Iterable<TradeOffer> offers, InventoryController inventoryController) {
        if (offers == null || inventoryController == null) {
            return null;
        }
        TradeOffer bestOffer = null;
        double bestRatio = 0.0D;
        for (TradeOffer offer : offers) {
            if (offer == null || offer.isDisabled() || !hasTradeInputItems(offer, inventoryController)) {
                continue;
            }
            double ratio = profitRatio(offer);
            if (ratio < MIN_PROFIT_RATIO) {
                continue;
            }
            if (bestOffer == null || ratio > bestRatio) {
                bestOffer = offer;
                bestRatio = ratio;
            }
        }
        return bestOffer;
    }

    private boolean hasTradeInputItems(TradeOffer offer, SimpleInventory inventory) {
        ItemStack secondBuyStack = offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::itemStack).orElse(ItemStack.EMPTY);
        return countItems(inventory, offer.getDisplayedFirstBuyItem()) >= offer.getDisplayedFirstBuyItem().getCount()
            && (secondBuyStack.isEmpty() || countItems(inventory, secondBuyStack) >= secondBuyStack.getCount());
    }

    private boolean hasTradeInputItems(TradeOffer offer, InventoryController inventoryController) {
        String firstItemId = Registries.ITEM.getId(offer.getDisplayedFirstBuyItem().getItem()).getPath();
        boolean firstEnough = inventoryController.countExactTarget(firstItemId) >= offer.getDisplayedFirstBuyItem().getCount();
        if (!firstEnough) {
            return false;
        }
        ItemStack secondBuy = offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::itemStack).orElse(ItemStack.EMPTY);
        if (secondBuy.isEmpty()) {
            return true;
        }
        String secondItemId = Registries.ITEM.getId(secondBuy.getItem()).getPath();
        return inventoryController.countExactTarget(secondItemId) >= secondBuy.getCount();
    }

    private int countItems(SimpleInventory inventory, ItemStack required) {
        if (inventory == null || required == null || required.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !ItemStack.areItemsAndComponentsEqual(stack, required)) {
                continue;
            }
            total += stack.getCount();
        }
        return total;
    }

    private double profitRatio(TradeOffer offer) {
        if (offer == null) {
            return 0.0D;
        }
        int inputValue = Math.max(1, offer.getDisplayedFirstBuyItem().getCount() + offer.getSecondBuyItem().map(net.minecraft.village.TradedItem::count).orElse(0));
        int outputValue = Math.max(0, offer.getSellItem().getCount());
        return (double) outputValue / inputValue;
    }
}
