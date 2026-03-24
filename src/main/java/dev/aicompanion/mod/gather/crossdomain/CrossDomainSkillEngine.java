package dev.aicompanion.mod.gather.crossdomain;

import dev.aicompanion.mod.gather.GatherSkillSetSupport;
import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;

public final class CrossDomainSkillEngine {
    public static final long TICK_INTERVAL = 120L;

    private final GatherSkillSetSupport support = new GatherSkillSetSupport();
    private final CrossDomainNbtSerializer serializer = new CrossDomainNbtSerializer();
    private final Map<String, List<String>> dependencyGraph = new LinkedHashMap<>();
    private final List<String> discoveredChains = new ArrayList<>();
    private String lastStatus = "gather:crossdomain:idle";
    private String lastBottleneck = "none";
    private long lastTick = Long.MIN_VALUE;

    public List<SkillRecord> bootstrapSkills() {
        return List.of(
            createWheatBreadTradeSkill(),
            createPotatoTradeSkill(),
            createSheepWoolBedSkill(),
            createCowLeatherArmorSkill(),
            createCombatLootUpgradeSkill(),
            createFoodSecuritySkill(),
            createSugarCaneToEnchantSkill(),
            createEmeraldToEnchantSkill(),
            createPotionCombatSkill()
        );
    }

    public void registerAll(SkillLibrary library) {
        this.support.registerAll(library, bootstrapSkills());
    }

    public SkillRecord createWheatBreadTradeSkill() {
        return chainSkill("chain_wheat_bread_trade", List.of("wheat_farm_cycle", "trade_execution"), "bread_economy");
    }

    public SkillRecord createPotatoTradeSkill() {
        return chainSkill("chain_potato_trade", List.of("potato_farm_cycle", "trade_execution"), "potato_export");
    }

    public SkillRecord createSheepWoolBedSkill() {
        return chainSkill("chain_sheep_wool_bed", List.of("sheep_breeding_cycle", "sheep_shearing_cycle", "sleep_cycle"), "bed_bootstrap");
    }

    public SkillRecord createCowLeatherArmorSkill() {
        return chainSkill("chain_cow_leather_armor", List.of("cow_breeding_cycle", "animal_slaughter_balance"), "early_armor");
    }

    public SkillRecord createCombatLootUpgradeSkill() {
        return this.support.skill(
            "chain_combat_loot_upgrade",
            "turn combat drops into crafted utility gains",
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("crossdomain", "combat", "loot"),
            List.of(),
            "status:skill.execute:crossdomain:combat_loot:start",
            "set:workflow=loot_to_arrow_tnt_lead",
            "return:skill.execute:crossdomain:combat_loot:done"
        );
    }

    public SkillRecord createFoodSecuritySkill() {
        return chainSkill("chain_food_security", List.of("crop_rotation", "auto_ranch_cycle", "food_cooking"), "food_security");
    }

    public SkillRecord createSugarCaneToEnchantSkill() {
        return chainSkill("chain_sugar_cane_enchant", List.of("sugar_cane_farm_cycle", "bookshelf_placement", "enchanting_strategy"), "paper_book_enchant");
    }

    public SkillRecord createEmeraldToEnchantSkill() {
        return chainSkill("chain_emerald_enchant", List.of("emerald_farming_loop", "enchant_book_hunt", "anvil_operations"), "emerald_book_upgrade");
    }

    public SkillRecord createPotionCombatSkill() {
        return chainSkill("chain_potion_combat", List.of("nether_wart_farm_cycle", "brewing_cycle"), "combat_potion_stock");
    }

    public String optimizeResourceFlow(Map<String, Object> dashboard) {
        buildDependencyGraph(dashboard);
        this.lastBottleneck = identifyBottleneck(dashboard);
        this.lastStatus = "gather:crossdomain:flow:bottleneck=" + this.lastBottleneck;
        return this.lastStatus;
    }

    public Map<String, List<String>> buildDependencyGraph(Map<String, Object> dashboard) {
        this.dependencyGraph.clear();
        this.dependencyGraph.put("wheat", List.of("chain_wheat_bread_trade", "chain_food_security"));
        this.dependencyGraph.put("potato", List.of("chain_potato_trade", "chain_food_security"));
        this.dependencyGraph.put("emerald", List.of("chain_emerald_enchant"));
        this.dependencyGraph.put("sugar_cane", List.of("chain_sugar_cane_enchant"));
        this.dependencyGraph.put("nether_wart", List.of("chain_potion_combat"));
        if (dashboard != null && stringValue(dashboard.get("survival_health")).contains("risk")) {
            this.dependencyGraph.put("food", List.of("chain_food_security", "chain_sheep_wool_bed"));
        }
        return Map.copyOf(this.dependencyGraph);
    }

    public String identifyBottleneck(Map<String, Object> dashboard) {
        Map<String, Integer> inventory = mapOfInt(dashboard == null ? null : dashboard.get("inventory_items"));
        return this.dependencyGraph.entrySet().stream()
            .sorted(Comparator.<Map.Entry<String, List<String>>>comparingInt(entry -> entry.getValue().size()).reversed()
                .thenComparingInt(entry -> inventory.getOrDefault(entry.getKey(), 0)))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse("none");
    }

    public List<String> discoverCrossDomainSkills(SkillLibrary library) {
        if (library == null) {
            return List.of();
        }
        LinkedHashSet<String> discovered = new LinkedHashSet<>();
        List<SkillRecord> all = library.registry().allSkills();
        for (SkillRecord left : all) {
            for (SkillRecord right : all) {
                if (left == right || left.category() == right.category()) {
                    continue;
                }
                if (sharesTag(left, right) || feedsDependency(left, right)) {
                    discovered.add(left.name() + "->" + right.name());
                }
            }
        }
        this.discoveredChains.clear();
        this.discoveredChains.addAll(discovered);
        return List.copyOf(this.discoveredChains);
    }

    public double evaluateChainEfficiency(List<String> skillChain, SkillLibrary library) {
        if (skillChain == null || skillChain.isEmpty() || library == null) {
            return 0.0D;
        }
        double total = 0.0D;
        for (String skillName : skillChain) {
            SkillRecord skill = library.retrieve(skillName);
            total += skill == null ? 0.0D : skill.successRate();
        }
        return Math.max(0.0D, Math.min(1.0D, (total / skillChain.size()) + Math.min(0.2D, skillChain.size() * 0.03D)));
    }

    public String handleChainFailure(String failedStep, List<String> completedSteps) {
        int completed = completedSteps == null ? 0 : completedSteps.size();
        this.lastStatus = "gather:crossdomain:rollback:failed=" + normalize(failedStep) + ":completed=" + completed;
        return this.lastStatus;
    }

    public String optimizeEconomyLoop(Map<String, Object> dashboard) {
        String bottleneck = identifyBottleneck(dashboard);
        this.lastStatus = "gather:crossdomain:economy_loop:bottleneck=" + bottleneck;
        return this.lastStatus;
    }

    public String optimizeFoodLoop(Map<String, Object> dashboard) {
        String bottleneck = identifyBottleneck(dashboard);
        this.lastStatus = "gather:crossdomain:food_loop:bottleneck=" + bottleneck;
        return this.lastStatus;
    }

    public void tick(long currentTick, SkillLibrary library, Map<String, Object> dashboard) {
        if (this.lastTick != Long.MIN_VALUE && currentTick - this.lastTick < TICK_INTERVAL) {
            return;
        }
        this.lastTick = currentTick;
        optimizeResourceFlow(dashboard);
        discoverCrossDomainSkills(library);
        if (!this.discoveredChains.isEmpty()) {
            this.lastStatus = "gather:crossdomain:discovered=" + this.discoveredChains.size() + ":bottleneck=" + this.lastBottleneck;
        }
    }

    public Map<String, String> snapshot() {
        return Map.of(
            "gather_crossdomain_status", this.lastStatus,
            "gather_crossdomain_bottleneck", this.lastBottleneck,
            "gather_crossdomain_chains", String.valueOf(this.discoveredChains.size())
        );
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putString("LastBottleneck", this.lastBottleneck);
        nbt.putLong("LastTick", this.lastTick);
        nbt.putString("Chains", String.join(",", this.discoveredChains));
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        this.lastStatus = nbt.getString("LastStatus");
        this.lastBottleneck = nbt.getString("LastBottleneck");
        this.lastTick = nbt.getLong("LastTick");
        this.discoveredChains.clear();
        for (String token : nbt.getString("Chains").split(",")) {
            String normalized = normalize(token);
            if (!normalized.isBlank()) {
                this.discoveredChains.add(normalized);
            }
        }
    }

    public CrossDomainNbtSerializer serializer() {
        return this.serializer;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    private SkillRecord chainSkill(String name, List<String> dependencies, String workflow) {
        List<String> lines = new ArrayList<>();
        lines.add("status:skill.execute:crossdomain:" + workflow + ":start");
        for (String dependency : dependencies) {
            lines.add("call:" + dependency);
        }
        lines.add("set:workflow=" + workflow);
        lines.add("return:skill.execute:crossdomain:" + workflow + ":done");
        return this.support.skill(name, "cross domain chain " + workflow, SkillRegistry.SkillCategory.UTILITY, new java.util.LinkedHashSet<>(java.util.List.of("crossdomain", workflow)), dependencies, lines.toArray(String[]::new));
    }

    private static boolean sharesTag(SkillRecord left, SkillRecord right) {
        for (String tag : left.tags()) {
            if (right.tags().contains(tag)) {
                return true;
            }
        }
        return false;
    }

    private static boolean feedsDependency(SkillRecord left, SkillRecord right) {
        for (String reward : left.tags()) {
            for (String dependency : right.dependencies()) {
                if (dependency.contains(reward) || reward.contains(dependency)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Map<String, Integer> mapOfInt(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, Integer> resolved = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            resolved.put(normalize(String.valueOf(entry.getKey())), entry.getValue() instanceof Number number ? (int) Math.round(number.doubleValue()) : 0);
        }
        return Map.copyOf(resolved);
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
