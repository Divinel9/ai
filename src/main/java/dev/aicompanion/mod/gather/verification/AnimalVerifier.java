package dev.aicompanion.mod.gather.verification;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class AnimalVerifier {
    public enum AnimalType {
        COW,
        SHEEP,
        PIG,
        CHICKEN,
        RABBIT,
        HORSE,
        BEE,
        WOLF,
        CAT
    }

    public enum ProductType {
        WOOL,
        MILK,
        EGG,
        MEAT,
        HONEY,
        LEATHER
    }

    public enum AnimalFailureCause {
        FENCE_BROKEN,
        ANIMAL_ESCAPED,
        NO_FOOD,
        MOB_KILLED,
        OVERCROWDED,
        LIGHTNING,
        UNKNOWN
    }

    public record VerificationSummary(String code, double score, AnimalFailureCause cause) {
    }

    private String lastStatus = "gather:verify:animal:idle";

    public VerificationSummary verifyPopulation(AnimalType type, int targetCount, int actualCount) {
        double score = targetCount <= 0 ? 1.0D : Math.max(0.0D, actualCount / (double) targetCount);
        this.lastStatus = "gather:verify:animal:population:type=" + normalize(type) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.5D ? AnimalFailureCause.UNKNOWN : AnimalFailureCause.NO_FOOD);
    }

    public VerificationSummary verifyProduction(AnimalType type, ProductType product, int expectedYield, int actualYield) {
        double score = expectedYield <= 0 ? 1.0D : Math.max(0.0D, actualYield / (double) expectedYield);
        this.lastStatus = "gather:verify:animal:production:type=" + normalize(type) + ":product=" + normalize(product) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.5D ? AnimalFailureCause.UNKNOWN : AnimalFailureCause.OVERCROWDED);
    }

    public VerificationSummary verifyPastureIntegrity(BlockPos pastureCenter, int intactFenceSegments, int expectedSegments, int escapedAnimals) {
        double fenceScore = expectedSegments <= 0 ? 1.0D : intactFenceSegments / (double) expectedSegments;
        double escapePenalty = escapedAnimals <= 0 ? 1.0D : Math.max(0.0D, 1.0D - escapedAnimals / 5.0D);
        double score = Math.max(0.0D, Math.min(1.0D, (fenceScore + escapePenalty) / 2.0D));
        this.lastStatus = "gather:verify:animal:pasture:center=" + formatPos(pastureCenter) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, escapedAnimals > 0 ? AnimalFailureCause.ANIMAL_ESCAPED : fenceScore < 0.8D ? AnimalFailureCause.FENCE_BROKEN : AnimalFailureCause.UNKNOWN);
    }

    public AnimalFailureCause analyzeAnimalFailure(VerificationSummary result) {
        return result == null ? AnimalFailureCause.UNKNOWN : result.cause();
    }

    public VerificationSummary trackBreedingSuccess(AnimalType type, int attempts, int successes) {
        double score = attempts <= 0 ? 1.0D : successes / (double) attempts;
        this.lastStatus = "gather:verify:animal:breeding:type=" + normalize(type) + ":score=" + percentage(score);
        return new VerificationSummary(this.lastStatus, score, score >= 0.5D ? AnimalFailureCause.UNKNOWN : AnimalFailureCause.NO_FOOD);
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private static int percentage(double score) {
        return (int) Math.round(Math.max(0.0D, Math.min(1.0D, score)) * 100.0D);
    }

    private static String normalize(Enum<?> value) {
        return value == null ? "none" : value.name().toLowerCase(Locale.ROOT);
    }

    private static String formatPos(BlockPos pos) {
        return pos == null ? "none" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }
}
