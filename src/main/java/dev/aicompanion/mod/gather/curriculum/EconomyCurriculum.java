package dev.aicompanion.mod.gather.curriculum;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class EconomyCurriculum {
    public enum EconStage {
        BARTER,
        TRADE,
        EMERALD_FARM,
        ENCHANT_HUNT,
        ECONOMY_MASTER
    }

    private EconStage currentStage = EconStage.BARTER;
    private String lastAdvanceCode = "curriculum:economy:stage=barter";
    private int lastEmeraldPerHour;
    private String lastTradeLoop = "trade_loop:none";

    public List<CurriculumGoal> goalsFor(EconStage stage) {
        return switch (stage == null ? EconStage.BARTER : stage) {
            case BARTER -> generateBarterStage();
            case TRADE -> generateTradeStage();
            case EMERALD_FARM -> generateEmeraldFarmStage();
            case ENCHANT_HUNT -> generateEnchantHuntStage();
            case ECONOMY_MASTER -> generateMasterStage();
        };
    }

    public List<CurriculumGoal> generateBarterStage() {
        return List.of(
            goal("economy_villager_search", SkillRegistry.SkillCategory.TRADING, 2, List.of(), List.of("villager_search")),
            goal("economy_basic_trade", SkillRegistry.SkillCategory.TRADING, 3, List.of("villager_search"), List.of("trade_execution"))
        );
    }

    public List<CurriculumGoal> generateTradeStage() {
        return List.of(
            goal("economy_offer_compare", SkillRegistry.SkillCategory.TRADING, 4, List.of("offer_scan"), List.of("price_comparison")),
            goal("economy_trade_route", SkillRegistry.SkillCategory.TRADING, 4, List.of("villager_search"), List.of("trade_route_optimizer"))
        );
    }

    public List<CurriculumGoal> generateEmeraldFarmStage() {
        return List.of(
            goal("economy_crop_loop", SkillRegistry.SkillCategory.TRADING, 5, List.of("wheat_farm_cycle"), List.of("emerald_farming_loop")),
            goal("economy_restock", SkillRegistry.SkillCategory.TRADING, 5, List.of("offer_scan"), List.of("trade_stock_management"))
        );
    }

    public List<CurriculumGoal> generateEnchantHuntStage() {
        return List.of(
            goal("economy_librarian_hunt", SkillRegistry.SkillCategory.TRADING, 6, List.of("emerald_farming_loop"), List.of("enchant_book_hunt")),
            goal("economy_villager_level", SkillRegistry.SkillCategory.TRADING, 6, List.of("trade_execution"), List.of("villager_level_up"))
        );
    }

    public List<CurriculumGoal> generateMasterStage() {
        return List.of(
            goal("economy_master_loop", SkillRegistry.SkillCategory.TRADING, 7, List.of("emerald_farming_loop", "enchant_book_hunt"), List.of("economy_master_loop")),
            goal("economy_trade_network", SkillRegistry.SkillCategory.TRADING, 7, List.of("trade_route_optimizer"), List.of("trade_network"))
        );
    }

    public EconStage detectEconStage(CompanionEntity companion) {
        Map<String, Integer> inventory = companion == null ? Map.of() : companion.getInventoryController().snapshotStoredItemCounts();
        int emeralds = inventory.getOrDefault("emerald", 0);
        boolean enchanted = inventory.keySet().stream().anyMatch(key -> key.startsWith("enchanted_book") || key.contains("diamond_"));
        EconStage detected;
        if (enchanted && emeralds >= 64) {
            detected = EconStage.ECONOMY_MASTER;
        } else if (enchanted || inventory.getOrDefault("bookshelf", 0) >= 15) {
            detected = EconStage.ENCHANT_HUNT;
        } else if (emeralds >= 24) {
            detected = EconStage.EMERALD_FARM;
        } else if (emeralds > 0 || inventory.containsKey("bread")) {
            detected = EconStage.TRADE;
        } else {
            detected = EconStage.BARTER;
        }
        if (detected != this.currentStage) {
            this.lastAdvanceCode = "curriculum:economy:advance:from=" + normalize(this.currentStage) + ":to=" + normalize(detected);
            this.currentStage = detected;
        }
        this.lastEmeraldPerHour = calculateEmeraldPerHour(companion);
        this.lastTradeLoop = recommendTradeLoop(companion);
        return detected;
    }

    public int calculateEmeraldPerHour(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        int emeralds = companion.getInventoryController().snapshotStoredItemCounts().getOrDefault("emerald", 0);
        long dayTick = Math.max(1L, companion.getWorld().getTime() % 24000L);
        return (int) Math.round((emeralds * 24000.0D) / dayTick);
    }

    public String recommendTradeLoop(CompanionEntity companion) {
        Map<String, Integer> inventory = companion == null ? Map.of() : companion.getInventoryController().snapshotStoredItemCounts();
        int wheat = inventory.getOrDefault("wheat", 0);
        int potato = inventory.getOrDefault("potato", 0);
        int carrot = inventory.getOrDefault("carrot", 0);
        if (wheat >= carrot && wheat >= potato) {
            return "trade_loop:wheat_to_farmer";
        }
        if (potato >= carrot) {
            return "trade_loop:potato_to_farmer";
        }
        return "trade_loop:carrot_to_farmer";
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("economy_stage", normalize(this.currentStage));
        snapshot.put("economy_stage_event", this.lastAdvanceCode);
        snapshot.put("economy_emerald_per_hour", String.valueOf(this.lastEmeraldPerHour));
        snapshot.put("economy_trade_loop", this.lastTradeLoop);
        return Map.copyOf(snapshot);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("EconomyStage", this.currentStage.name());
        nbt.putString("EconomyStageEvent", this.lastAdvanceCode);
        nbt.putInt("EconomyEmeraldPerHour", this.lastEmeraldPerHour);
        nbt.putString("EconomyTradeLoop", this.lastTradeLoop);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        try {
            this.currentStage = EconStage.valueOf(nbt.getString("EconomyStage"));
        } catch (IllegalArgumentException ignored) {
            this.currentStage = EconStage.BARTER;
        }
        this.lastAdvanceCode = nbt.getString("EconomyStageEvent");
        this.lastEmeraldPerHour = nbt.getInt("EconomyEmeraldPerHour");
        this.lastTradeLoop = nbt.getString("EconomyTradeLoop");
    }

    public EconStage currentStage() {
        return this.currentStage;
    }

    private CurriculumGoal goal(String description, SkillRegistry.SkillCategory category, int difficulty, List<String> required, List<String> rewards) {
        return new CurriculumGoal(description, category, difficulty, required, rewards, CurriculumGoal.GoalStatus.PENDING);
    }

    private static String normalize(EconStage stage) {
        return (stage == null ? EconStage.BARTER : stage).name().toLowerCase(Locale.ROOT);
    }
}
