package dev.aicompanion.mod.gather.verification;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.item.Item;

public final class TradeVerifier {
    public static final double MIN_PROFIT_RATIO = 1.0D;

    public enum TradeFailureCause {
        VILLAGER_DEAD,
        VILLAGER_MOVED,
        OUT_OF_STOCK,
        INSUFFICIENT_PAYMENT,
        WRONG_VILLAGER,
        UNKNOWN
    }

    public record TradeRecord(String itemId, int inputValue, int outputValue, int quantity, long timeTaken) {
    }

    public record VerificationSummary(String code, double score, TradeFailureCause cause) {
    }

    private String lastStatus = "gather:verify:trade:idle";

    public VerificationSummary verifyProfitability(TradeRecord trade) {
        TradeRecord safeTrade = trade == null ? new TradeRecord("none", 0, 0, 0, 0L) : trade;
        double ratio = safeTrade.inputValue() <= 0 ? safeTrade.outputValue() > 0 ? 2.0D : 1.0D : safeTrade.outputValue() / (double) safeTrade.inputValue();
        this.lastStatus = "gather:verify:trade:profit:item=" + safeTrade.itemId() + ":ratio=" + percentage(ratio);
        return new VerificationSummary(this.lastStatus, Math.min(1.0D, ratio / Math.max(MIN_PROFIT_RATIO, 0.01D)), ratio >= MIN_PROFIT_RATIO ? TradeFailureCause.UNKNOWN : TradeFailureCause.INSUFFICIENT_PAYMENT);
    }

    public VerificationSummary verifyTargetAcquisition(Item targetItem, int targetCount, int actualCount) {
        String itemId = targetItem == null ? "none" : net.minecraft.registry.Registries.ITEM.getId(targetItem).getPath();
        double score = targetCount <= 0 ? 1.0D : Math.max(0.0D, actualCount / (double) targetCount);
        this.lastStatus = "gather:verify:trade:target:item=" + itemId + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.5D ? TradeFailureCause.UNKNOWN : TradeFailureCause.OUT_OF_STOCK);
    }

    public VerificationSummary verifyEmeraldBalance(int emeraldsBefore, int emeraldsAfter, int expectedGain) {
        int delta = emeraldsAfter - emeraldsBefore;
        double score = expectedGain <= 0 ? (delta >= 0 ? 1.0D : 0.0D) : Math.max(0.0D, delta / (double) expectedGain);
        this.lastStatus = "gather:verify:trade:emerald:delta=" + delta + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.5D ? TradeFailureCause.UNKNOWN : TradeFailureCause.INSUFFICIENT_PAYMENT);
    }

    public VerificationSummary verifyTradeEfficiency(long timeTaken, int tradesCompleted) {
        double perMinute = timeTaken <= 0L ? tradesCompleted : (tradesCompleted * 1200.0D) / timeTaken;
        double score = Math.min(1.0D, perMinute / 4.0D);
        this.lastStatus = "gather:verify:trade:efficiency:per_minute=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.4D ? TradeFailureCause.UNKNOWN : TradeFailureCause.VILLAGER_MOVED);
    }

    public VerificationSummary verifyLevelUp(UUID villagerId, int expectedLevel, int actualLevel) {
        double score = expectedLevel <= 0 ? 1.0D : Math.max(0.0D, actualLevel / (double) expectedLevel);
        this.lastStatus = "gather:verify:trade:level:villager=" + sanitize(villagerId) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.5D ? TradeFailureCause.UNKNOWN : TradeFailureCause.OUT_OF_STOCK);
    }

    public TradeFailureCause analyzeTradeFailure(VerificationSummary result) {
        return result == null ? TradeFailureCause.UNKNOWN : result.cause();
    }

    public VerificationSummary detectStockDepletion(UUID villagerId, int offerIndex) {
        this.lastStatus = "gather:verify:trade:stock:villager=" + sanitize(villagerId) + ":offer=" + Math.max(0, offerIndex);
        return new VerificationSummary(this.lastStatus, 0.0D, TradeFailureCause.OUT_OF_STOCK);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static int percentage(double score) {
        return (int) Math.round(Math.max(0.0D, Math.min(1.0D, score)) * 100.0D);
    }

    private static String sanitize(UUID uuid) {
        return uuid == null ? "none" : uuid.toString().toLowerCase(Locale.ROOT);
    }
}
