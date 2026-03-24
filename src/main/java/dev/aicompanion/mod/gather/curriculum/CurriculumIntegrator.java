package dev.aicompanion.mod.gather.curriculum;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class CurriculumIntegrator {
    public static final long TICK_INTERVAL = 60L;

    public enum CurriculumType {
        SURVIVAL,
        ECONOMY,
        FARMING
    }

    private final SurvivalCurriculum survivalCurriculum = new SurvivalCurriculum();
    private final EconomyCurriculum economyCurriculum = new EconomyCurriculum();
    private final FarmingCurriculum farmingCurriculum = new FarmingCurriculum();
    private final CurriculumProgressDisplay progressDisplay = new CurriculumProgressDisplay();
    private final GatherCurriculumNbtSerializer serializer = new GatherCurriculumNbtSerializer();
    private CurriculumType activeCurriculum = CurriculumType.SURVIVAL;
    private CurriculumGoal activeGoal;
    private String playerOverride = "";
    private String lastSummary = "curriculum:daily:none";
    private String lastStatus = "curriculum:active:survival";
    private long lastTick = Long.MIN_VALUE;

    public CurriculumType selectActiveCurriculum(CompanionEntity companion, Map<String, Object> dashboard) {
        if (!this.playerOverride.isBlank()) {
            if (this.playerOverride.contains("economy")) {
                return CurriculumType.ECONOMY;
            }
            if (this.playerOverride.contains("farming")) {
                return CurriculumType.FARMING;
            }
            return CurriculumType.SURVIVAL;
        }
        String survivalHealth = stringValue(dashboard.get("survival_health"));
        String utilityHealth = stringValue(dashboard.get("utility_health"));
        int hostileRisk = containsRisk(survivalHealth) || containsRisk(utilityHealth) ? 2 : 0;
        if (companion != null && companion.getHealth() <= 10.0D) {
            hostileRisk += 2;
        }
        if (hostileRisk > 0) {
            return CurriculumType.SURVIVAL;
        }
        Map<String, Integer> inventory = companion == null ? Map.of() : companion.getInventoryController().snapshotStoredItemCounts();
        if (inventory.getOrDefault("emerald", 0) < 12 && inventory.getOrDefault("bread", 0) > 8) {
            return CurriculumType.ECONOMY;
        }
        return CurriculumType.FARMING;
    }

    public CurriculumGoal resolveConflict(CurriculumGoal left, CurriculumGoal right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        int leftWeight = priorityWeight(left);
        int rightWeight = priorityWeight(right);
        if (leftWeight != rightWeight) {
            return leftWeight > rightWeight ? left : right;
        }
        return left.difficulty() >= right.difficulty() ? left : right;
    }

    public void applyPlayerOverride(String command) {
        this.playerOverride = normalize(command);
    }

    public String generateDailySummary(Map<String, Object> dashboard) {
        Map<?, ?> farmStats = mapValue(dashboard.get("farm_stats"));
        Map<?, ?> tradeStats = mapValue(dashboard.get("trade_stats"));
        Map<?, ?> animalStats = mapValue(dashboard.get("animal_stats"));
        int harvest = intValue(farmStats.get("total_harvest"));
        int trades = intValue(tradeStats.get("trades"));
        int products = animalStats.values().stream().mapToInt(CurriculumIntegrator::intValue).sum();
        this.lastSummary = "curriculum:daily:harvest=" + harvest + ":trades=" + trades + ":products=" + products;
        return this.lastSummary;
    }

    public void resetAll() {
        this.playerOverride = "";
        this.activeCurriculum = CurriculumType.SURVIVAL;
        this.activeGoal = null;
        this.lastSummary = "curriculum:daily:reset";
        this.lastStatus = "curriculum:active:survival";
    }

    public void tick(CompanionEntity companion, long currentTick, Map<String, Object> dashboard, AutoCurriculumEngine curriculumEngine) {
        if (this.lastTick != Long.MIN_VALUE && currentTick - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = currentTick;
        this.survivalCurriculum.detectCurrentStage(companion);
        this.economyCurriculum.detectEconStage(companion);
        this.farmingCurriculum.detectCurrentStage(companion);
        this.progressDisplay.collectAllProgress(this.survivalCurriculum, this.economyCurriculum, this.farmingCurriculum);
        this.activeCurriculum = selectActiveCurriculum(companion, dashboard == null ? Map.of() : dashboard);
        List<CurriculumGoal> candidates = goalsForActive();
        this.activeGoal = candidates.isEmpty() ? null : candidates.get(0);
        if (curriculumEngine != null && this.activeGoal != null) {
            CurriculumGoal chosen = resolveConflict(curriculumEngine.currentGoal(), this.activeGoal);
            if (chosen != null && (curriculumEngine.currentGoal() == null || !curriculumEngine.currentGoal().description().equals(chosen.description()))) {
                curriculumEngine.recordCompletion(curriculumEngine.currentGoal(), false, 0L);
            }
        }
        this.lastStatus = "curriculum:active:" + this.activeCurriculum.name().toLowerCase(Locale.ROOT)
            + ":goal=" + (this.activeGoal == null ? "none" : this.activeGoal.description())
            + ":next=" + this.progressDisplay.getNextMilestone();
        generateDailySummary(dashboard == null ? Map.of() : dashboard);
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.putAll(this.survivalCurriculum.snapshot());
        snapshot.putAll(this.economyCurriculum.snapshot());
        snapshot.putAll(this.farmingCurriculum.snapshot());
        snapshot.put("curriculum_active", this.activeCurriculum.name().toLowerCase(Locale.ROOT));
        snapshot.put("curriculum_goal", this.activeGoal == null ? "none" : this.activeGoal.description());
        snapshot.put("curriculum_status", this.lastStatus);
        snapshot.put("curriculum_daily_summary", this.lastSummary);
        snapshot.put("curriculum_next_milestone", this.progressDisplay.getNextMilestone());
        snapshot.put("curriculum_survival_pct", String.valueOf(this.progressDisplay.calculatePercentage("survival")));
        snapshot.put("curriculum_economy_pct", String.valueOf(this.progressDisplay.calculatePercentage("economy")));
        snapshot.put("curriculum_farming_pct", String.valueOf(this.progressDisplay.calculatePercentage("farming")));
        return Map.copyOf(snapshot);
    }

    public SurvivalCurriculum survivalCurriculum() {
        return this.survivalCurriculum;
    }

    public EconomyCurriculum economyCurriculum() {
        return this.economyCurriculum;
    }

    public FarmingCurriculum farmingCurriculum() {
        return this.farmingCurriculum;
    }

    public CurriculumGoal activeGoal() {
        return this.activeGoal;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public String lastSummary() {
        return this.lastSummary;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("ActiveCurriculum", this.activeCurriculum.name());
        nbt.putString("PlayerOverride", this.playerOverride);
        nbt.putString("LastSummary", this.lastSummary);
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putLong("LastTick", this.lastTick);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        try {
            this.activeCurriculum = CurriculumType.valueOf(nbt.getString("ActiveCurriculum"));
        } catch (IllegalArgumentException ignored) {
            this.activeCurriculum = CurriculumType.SURVIVAL;
        }
        this.playerOverride = nbt.getString("PlayerOverride");
        this.lastSummary = nbt.getString("LastSummary");
        this.lastStatus = nbt.getString("LastStatus");
        this.lastTick = nbt.getLong("LastTick");
    }

    private List<CurriculumGoal> goalsForActive() {
        return switch (this.activeCurriculum) {
            case SURVIVAL -> this.survivalCurriculum.goalsFor(this.survivalCurriculum.currentStage());
            case ECONOMY -> this.economyCurriculum.goalsFor(this.economyCurriculum.currentStage());
            case FARMING -> this.farmingCurriculum.goalsFor(this.farmingCurriculum.currentStage());
        };
    }

    private static int priorityWeight(CurriculumGoal goal) {
        if (goal == null) {
            return 0;
        }
        return switch (goal.category()) {
            case UTILITY, COMBAT -> 3;
            case TRADING -> 2;
            case FARMING -> 1;
            default -> 1;
        } + goal.difficulty();
    }

    private static boolean containsRisk(String status) {
        String normalized = normalize(status);
        return normalized.contains("risk") || normalized.contains("watch") || normalized.contains("degraded") || normalized.contains("unsafe");
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private static Map<?, ?> mapValue(Object value) {
        return value instanceof Map<?, ?> map ? map : Map.of();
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
}
