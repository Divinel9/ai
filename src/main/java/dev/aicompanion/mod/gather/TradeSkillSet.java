package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TradeSkillSet {
    public static final int VILLAGE_SEARCH_RADIUS = 64;
    public static final long RESTOCK_CHECK_INTERVAL_TICKS = 24000L;
    public static final int MAX_VILLAGER_LEVEL = 5;

    private final GatherSkillSetSupport support = new GatherSkillSetSupport();

    public List<SkillRecord> allSkills() {
        List<SkillRecord> skills = new ArrayList<>();
        skills.add(createVillagerSearchSkill());
        skills.add(createOfferScanSkill());
        skills.add(createOptimalTradeSkill());
        skills.add(createTradeExecutionSkill());
        skills.add(createEmeraldFarmingSkill());
        skills.add(createEnchantBookHuntSkill());
        skills.add(createVillagerLevelUpSkill());
        skills.add(createJobAssignmentSkill());
        skills.add(createTradeRouteSkill());
        skills.add(createPriceComparisonSkill());
        skills.add(createStockManagementSkill());
        return List.copyOf(skills);
    }

    public void registerAll(SkillLibrary library) {
        this.support.registerAll(library, allSkills());
    }

    public SkillRecord createVillagerSearchSkill() {
        return this.support.skill(
            "villager_search",
            "search nearby villages and record merchants by profession",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "villager", "search"),
            List.of(),
            "status:skill.execute:trade:search:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=scan_trade",
            "set:requested_trade_target=nearby",
            "set:search_radius=" + VILLAGE_SEARCH_RADIUS,
            "set:workflow=village_scan_memory",
            "expect:move>=1",
            "return:skill.execute:trade:search:done"
        );
    }

    public SkillRecord createOfferScanSkill() {
        return tradeSkill("offer_scan", "scan_trade", "scan_visible_offers", List.of("villager_search"));
    }

    public SkillRecord createOptimalTradeSkill() {
        return this.support.skill(
            "optimal_trade_selector",
            "score visible offers by profit route and target demand",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "optimization", "offers"),
            List.of("offer_scan"),
            "status:skill.execute:trade:optimize:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=scan_trade",
            "set:requested_trade_target=best_value",
            "set:workflow=profit_ratio_goal_path",
            "return:skill.execute:trade:optimize:done"
        );
    }

    public SkillRecord createTradeExecutionSkill() {
        return tradeSkill("trade_execution", "open_trade", "execute_best_offer", List.of("optimal_trade_selector"));
    }

    public SkillRecord createEmeraldFarmingSkill() {
        return this.support.skill(
            "emerald_farming_loop",
            "turn farm surplus into emeralds through farmer trade loops",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "emerald", "farming"),
            List.of("trade_execution", "villager_search"),
            "status:skill.execute:trade:emerald:start",
            "call:offer_scan",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=open_trade",
            "set:requested_trade_target=farmer",
            "set:workflow=crop_to_emerald_loop",
            "return:skill.execute:trade:emerald:done"
        );
    }

    public SkillRecord createEnchantBookHuntSkill() {
        return this.support.skill(
            "enchant_book_hunt",
            "scan librarian offers and trade when high value books appear",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "librarian", "enchant_book"),
            List.of("offer_scan", "trade_execution"),
            "status:skill.execute:trade:book_hunt:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=open_trade",
            "set:requested_trade_target=librarian",
            "set:workflow=scan_and_buy_book",
            "return:skill.execute:trade:book_hunt:done"
        );
    }

    public SkillRecord createVillagerLevelUpSkill() {
        return this.support.skill(
            "villager_level_up",
            "repeat low friction trades until a villager reaches the target level",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "villager", "level"),
            List.of("trade_execution"),
            "status:skill.execute:trade:level:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=resume_trade",
            "set:requested_trade_target=merchant",
            "set:target_level=" + MAX_VILLAGER_LEVEL,
            "set:workflow=repeat_until_unlock",
            "return:skill.execute:trade:level:done"
        );
    }

    public SkillRecord createJobAssignmentSkill() {
        return this.support.skill(
            "villager_job_assignment",
            "assign a profession workstation to an available villager",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "villager", "profession"),
            List.of("villager_search"),
            "status:skill.execute:trade:job:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=scan_trade",
            "set:requested_trade_target=unemployed",
            "set:workflow=profession_bootstrap",
            "return:skill.execute:trade:job:done"
        );
    }

    public SkillRecord createTradeRouteSkill() {
        return this.support.skill(
            "trade_route_optimizer",
            "visit multiple merchants in a travel efficient route",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "route", "optimization"),
            List.of("villager_search", "offer_scan"),
            "status:skill.execute:trade:route:start",
            "call:villager_search",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=scan_trade",
            "set:requested_trade_target=route",
            "set:workflow=merchant_tsp_approx",
            "expect:move>=1",
            "return:skill.execute:trade:route:done"
        );
    }

    public SkillRecord createPriceComparisonSkill() {
        return this.support.skill(
            "price_comparison",
            "compare the same item across merchants and prefer the best discount",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "price", "comparison"),
            List.of("offer_scan"),
            "status:skill.execute:trade:price:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=scan_trade",
            "set:requested_trade_target=price_compare",
            "set:workflow=discount_and_stock_compare",
            "return:skill.execute:trade:price:done"
        );
    }

    public SkillRecord createStockManagementSkill() {
        return this.support.skill(
            "trade_stock_management",
            "track depleted offers and revisit when restock windows open",
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", "restock", "stock"),
            List.of("offer_scan"),
            "status:skill.execute:trade:stock:start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=resume_trade",
            "set:requested_trade_target=restock",
            "set:restock_interval=" + RESTOCK_CHECK_INTERVAL_TICKS,
            "set:workflow=restock_revisit",
            "return:skill.execute:trade:stock:done"
        );
    }

    private SkillRecord tradeSkill(String name, String action, String workflow, List<String> dependencies) {
        return this.support.skill(
            name,
            "trade skill for action " + action,
            SkillRegistry.SkillCategory.TRADING,
            Set.of("trade", action, workflow),
            dependencies,
            "status:skill.execute:trade:" + action + ":start",
            "set:directive=TRADE_ASSIST",
            "set:requested_trade_action=" + action,
            "set:requested_trade_target=merchant",
            "set:workflow=" + workflow,
            "expect:move>=1",
            "return:skill.execute:trade:" + action + ":done"
        );
    }
}
