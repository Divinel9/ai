package dev.aicompanion.mod.gather.verification;

import java.util.List;
import java.util.Locale;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;

public final class UtilityVerifier {
    public record VerificationSummary(String code, double score) {
    }

    private String lastStatus = "gather:verify:utility:idle";

    public VerificationSummary verifyEnchantResult(Item item, RegistryEntry<Enchantment> expected, boolean matched) {
        String itemId = item == null ? "none" : net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        String enchantId = expected == null ? "none" : expected.getKey().map(k -> k.getValue().getPath()).orElse("unknown");
        double score = matched ? 1.0D : 0.0D;
        this.lastStatus = "gather:verify:utility:enchant:item=" + itemId + ":enchant=" + enchantId + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score);
    }

    public VerificationSummary verifyBrewingResult(String expectedPotion, Item actual) {
        String itemId = actual == null ? "none" : net.minecraft.registry.Registries.ITEM.getId(actual).getPath();
        boolean matched = itemId.contains(normalize(expectedPotion));
        double score = matched ? 1.0D : 0.0D;
        this.lastStatus = "gather:verify:utility:brew:expected=" + normalize(expectedPotion) + ":actual=" + itemId + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score);
    }

    public VerificationSummary verifyFurnaceEfficiency(int inputCount, int outputCount, long timeTaken) {
        double ratio = inputCount <= 0 ? 1.0D : outputCount / (double) inputCount;
        double speed = timeTaken <= 0L ? 1.0D : Math.min(1.0D, 400.0D / timeTaken);
        double score = Math.max(0.0D, Math.min(1.0D, (ratio + speed) / 2.0D));
        this.lastStatus = "gather:verify:utility:furnace:score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score);
    }

    public VerificationSummary verifyFishingYield(int attempts, int catches, List<Item> items) {
        double catchRate = attempts <= 0 ? 0.0D : catches / (double) attempts;
        long valuable = (items == null ? List.<Item>of() : items).stream()
            .filter(item -> item != null && !net.minecraft.registry.Registries.ITEM.getId(item).getPath().contains("fish"))
            .count();
        double valueBonus = catches <= 0 ? 0.0D : valuable / (double) catches;
        double score = Math.min(1.0D, catchRate + valueBonus * 0.5D);
        this.lastStatus = "gather:verify:utility:fishing:score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static int percentage(double score) {
        return (int) Math.round(Math.max(0.0D, Math.min(1.0D, score)) * 100.0D);
    }

    private static String normalize(String value) {
        return value == null ? "none" : value.trim().toLowerCase(Locale.ROOT);
    }
}
