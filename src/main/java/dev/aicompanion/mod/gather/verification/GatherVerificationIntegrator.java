package dev.aicompanion.mod.gather.verification;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.curriculum.CurriculumIntegrator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class GatherVerificationIntegrator {
    public static final long TICK_INTERVAL = 40L;

    public record GatherAction(String domain, String action, String target, int expected, int actual, long duration) {
    }

    public record GatherVerificationStats(double farmingSuccessRate, double tradeProfitRate, double animalGrowthRate, double utilityEfficiency) {
    }

    private final FarmingVerifier farmingVerifier = new FarmingVerifier();
    private final TradeVerifier tradeVerifier = new TradeVerifier();
    private final AnimalVerifier animalVerifier = new AnimalVerifier();
    private final UtilityVerifier utilityVerifier = new UtilityVerifier();
    private final GatherVerificationNbtSerializer serializer = new GatherVerificationNbtSerializer();
    private final List<String> recentResults = new ArrayList<>();
    private long lastTick = Long.MIN_VALUE;
    private String lastStatus = "gather:verify:idle";
    private int farmingPasses;
    private int tradePasses;
    private int animalPasses;
    private int utilityPasses;
    private int farmingChecks;
    private int tradeChecks;
    private int animalChecks;
    private int utilityChecks;

    public String verify(GatherAction action) {
        if (action == null) {
            return this.lastStatus;
        }
        String domain = normalize(action.domain());
        String status;
        switch (domain) {
            case "farming" -> {
                FarmingVerifier.VerificationSummary result = this.farmingVerifier.verifyHarvestYield(resolveCrop(action.target()), action.expected(), action.actual());
                status = result.code();
                this.farmingChecks++;
                if (result.score() >= FarmingVerifier.SUCCESS_THRESHOLD) {
                    this.farmingPasses++;
                }
            }
            case "trade" -> {
                TradeVerifier.VerificationSummary result = this.tradeVerifier.verifyProfitability(new TradeVerifier.TradeRecord(normalize(action.target()), action.expected(), action.actual(), 1, action.duration()));
                status = result.code();
                this.tradeChecks++;
                if (result.score() >= 1.0D) {
                    this.tradePasses++;
                }
            }
            case "animal" -> {
                AnimalVerifier.VerificationSummary result = this.animalVerifier.verifyPopulation(resolveAnimal(action.target()), action.expected(), action.actual());
                status = result.code();
                this.animalChecks++;
                if (result.score() >= 0.5D) {
                    this.animalPasses++;
                }
            }
            default -> {
                UtilityVerifier.VerificationSummary result = this.utilityVerifier.verifyFurnaceEfficiency(action.expected(), action.actual(), action.duration());
                status = result.code();
                this.utilityChecks++;
                if (result.score() >= 0.5D) {
                    this.utilityPasses++;
                }
            }
        }
        this.lastStatus = status;
        this.recentResults.add(status);
        while (this.recentResults.size() > 24) {
            this.recentResults.remove(0);
        }
        return status;
    }

    public GatherVerificationStats collectStats() {
        return new GatherVerificationStats(rate(this.farmingPasses, this.farmingChecks), rate(this.tradePasses, this.tradeChecks), rate(this.animalPasses, this.animalChecks), rate(this.utilityPasses, this.utilityChecks));
    }

    public void feedbackToCurriculum(String result, CurriculumIntegrator integrator) {
        if (integrator == null || result == null || result.isBlank()) {
            return;
        }
        String normalized = normalize(result);
        if (normalized.contains("trade") && normalized.contains("score=0")) {
            integrator.applyPlayerOverride("economy");
        } else if (normalized.contains("farming") && normalized.contains("light")) {
            integrator.applyPlayerOverride("survival");
        } else if (normalized.contains("animal") && normalized.contains("escaped")) {
            integrator.applyPlayerOverride("farming");
        }
    }

    public void tick(CompanionEntity companion, long currentTick, Map<String, Object> dashboard, CurriculumIntegrator integrator) {
        if (this.lastTick != Long.MIN_VALUE && currentTick - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = currentTick;
        Map<?, ?> farmStats = mapValue(dashboard.get("farm_stats"));
        Map<?, ?> tradeStats = mapValue(dashboard.get("trade_stats"));
        Map<?, ?> animalStats = mapValue(dashboard.get("animal_stats"));
        Map<?, ?> utilityStats = mapValue(dashboard.get("utility_stats"));
        String farmResult = verify(new GatherAction("farming", "harvest", "wheat", Math.max(1, intValue(farmStats.get("managed_fields"))), intValue(farmStats.get("total_harvest")), 0L));
        String tradeResult = verify(new GatherAction("trade", "trade", "emerald", Math.max(1, intValue(tradeStats.get("trades"))), intValue(tradeStats.get("profit")), 200L));
        String animalResult = verify(new GatherAction("animal", "breed", "cow", Math.max(1, intValue(animalStats.get("population"))), sumMap(animalStats.get("products")), 0L));
        String utilityResult = verify(new GatherAction("utility", "furnace", "smelt", Math.max(1, intValue(utilityStats.get("furnace_runs"))), intValue(utilityStats.get("organize_count")), 200L));
        feedbackToCurriculum(firstNonBlank(farmResult, tradeResult, animalResult, utilityResult), integrator);
        this.lastStatus = firstNonBlank(utilityResult, animalResult, tradeResult, farmResult, "gather:verify:stable");
    }

    public Map<String, String> snapshot() {
        GatherVerificationStats stats = collectStats();
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("gather_verification_status", this.lastStatus);
        snapshot.put("gather_verification_recent", this.recentResults.isEmpty() ? "none" : this.recentResults.get(this.recentResults.size() - 1));
        snapshot.put("gather_verification_farming", String.valueOf((int) Math.round(stats.farmingSuccessRate() * 100.0D)));
        snapshot.put("gather_verification_trade", String.valueOf((int) Math.round(stats.tradeProfitRate() * 100.0D)));
        snapshot.put("gather_verification_animal", String.valueOf((int) Math.round(stats.animalGrowthRate() * 100.0D)));
        snapshot.put("gather_verification_utility", String.valueOf((int) Math.round(stats.utilityEfficiency() * 100.0D)));
        return Map.copyOf(snapshot);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putLong("LastTick", this.lastTick);
        nbt.putInt("FarmingPasses", this.farmingPasses);
        nbt.putInt("TradePasses", this.tradePasses);
        nbt.putInt("AnimalPasses", this.animalPasses);
        nbt.putInt("UtilityPasses", this.utilityPasses);
        nbt.putInt("FarmingChecks", this.farmingChecks);
        nbt.putInt("TradeChecks", this.tradeChecks);
        nbt.putInt("AnimalChecks", this.animalChecks);
        nbt.putInt("UtilityChecks", this.utilityChecks);
        nbt.putString("Recent", String.join(",", this.recentResults));
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        this.lastStatus = nbt.getString("LastStatus");
        this.lastTick = nbt.getLong("LastTick");
        this.farmingPasses = nbt.getInt("FarmingPasses");
        this.tradePasses = nbt.getInt("TradePasses");
        this.animalPasses = nbt.getInt("AnimalPasses");
        this.utilityPasses = nbt.getInt("UtilityPasses");
        this.farmingChecks = nbt.getInt("FarmingChecks");
        this.tradeChecks = nbt.getInt("TradeChecks");
        this.animalChecks = nbt.getInt("AnimalChecks");
        this.utilityChecks = nbt.getInt("UtilityChecks");
        this.recentResults.clear();
        for (String token : nbt.getString("Recent").split(",")) {
            String normalized = normalize(token);
            if (!normalized.isBlank()) {
                this.recentResults.add(normalized);
            }
        }
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public GatherVerificationNbtSerializer serializer() {
        return this.serializer;
    }

    private static FarmingVerifier.CropType resolveCrop(String value) {
        String normalized = normalize(value);
        if (normalized.contains("potato")) {
            return FarmingVerifier.CropType.POTATO;
        }
        if (normalized.contains("carrot")) {
            return FarmingVerifier.CropType.CARROT;
        }
        if (normalized.contains("beet")) {
            return FarmingVerifier.CropType.BEETROOT;
        }
        if (normalized.contains("sugar")) {
            return FarmingVerifier.CropType.SUGAR_CANE;
        }
        if (normalized.contains("melon")) {
            return FarmingVerifier.CropType.MELON;
        }
        if (normalized.contains("pumpkin")) {
            return FarmingVerifier.CropType.PUMPKIN;
        }
        return FarmingVerifier.CropType.WHEAT;
    }

    private static AnimalVerifier.AnimalType resolveAnimal(String value) {
        String normalized = normalize(value);
        if (normalized.contains("sheep")) {
            return AnimalVerifier.AnimalType.SHEEP;
        }
        if (normalized.contains("pig")) {
            return AnimalVerifier.AnimalType.PIG;
        }
        if (normalized.contains("chicken")) {
            return AnimalVerifier.AnimalType.CHICKEN;
        }
        if (normalized.contains("horse")) {
            return AnimalVerifier.AnimalType.HORSE;
        }
        return AnimalVerifier.AnimalType.COW;
    }

    private static double rate(int pass, int total) {
        return total <= 0 ? 0.0D : pass / (double) total;
    }

    @SuppressWarnings("unchecked")
    private static Map<?, ?> mapValue(Object value) {
        return value instanceof Map<?, ?> map ? map : Map.of();
    }

    private static int sumMap(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            return 0;
        }
        return map.values().stream().mapToInt(GatherVerificationIntegrator::intValue).sum();
    }

    private static int intValue(Object value) {
        if (value instanceof Number number) {
            return (int) Math.round(number.doubleValue());
        }
        if (value instanceof String string) {
            try {
                return Integer.parseInt(string);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
