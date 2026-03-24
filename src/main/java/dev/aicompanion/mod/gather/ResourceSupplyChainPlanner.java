package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ResourceSupplyChainPlanner {
    static final int MAX_CHAIN_STEPS = 8;
    static final int MAX_CHAINS = 16;

    record ChainStep(String action, String input, String output, int quantity) {}
    record SupplyChain(String targetItem, List<ChainStep> steps, int totalMinutes, String statusCode) {}

    SupplyChain planChain(String targetItem, int quantity) {
        try {
            if (targetItem == null || targetItem.isBlank() || quantity <= 0) {
                return new SupplyChain("", List.of(), 0, "chain:empty");
            }
            List<ChainStep> steps = buildSteps(targetItem.toLowerCase(Locale.ROOT), quantity);
            int totalMinutes = steps.size() * 2;
            return new SupplyChain(targetItem, steps, totalMinutes, "chain:ok:steps=" + steps.size());
        } catch (Exception e) {
            return new SupplyChain(targetItem, List.of(), 0, "chain:error:" + e.getMessage());
        }
    }

    Map<String, Integer> calculateRawMaterials(SupplyChain chain) {
        try {
            if (chain == null || chain.steps().isEmpty()) {
                return Map.of();
            }
            Map<String, Integer> raw = new LinkedHashMap<>();
            for (ChainStep step : chain.steps()) {
                if ("mine".equals(step.action()) || "gather".equals(step.action()) || "farm".equals(step.action())) {
                    raw.merge(step.input(), step.quantity(), Integer::sum);
                }
            }
            return Map.copyOf(raw);
        } catch (Exception e) {
            return Map.of();
        }
    }

    double estimateEfficiency(SupplyChain chain) {
        try {
            if (chain == null || chain.steps().isEmpty()) {
                return 0.0D;
            }
            int totalInputs = 0;
            int totalOutputs = 0;
            for (ChainStep step : chain.steps()) {
                totalInputs += step.quantity();
                totalOutputs += step.quantity();
            }
            return totalInputs > 0 ? (double) totalOutputs / totalInputs : 0.0D;
        } catch (Exception e) {
            return 0.0D;
        }
    }

    String emitCode(SupplyChain chain) {
        if (chain == null) {
            return "chain:none";
        }
        return chain.statusCode();
    }

    private List<ChainStep> buildSteps(String target, int quantity) {
        List<ChainStep> steps = new ArrayList<>();
        switch (target) {
            case "iron_ingot" -> {
                steps.add(new ChainStep("mine", "iron_ore", "raw_iron", quantity));
                steps.add(new ChainStep("smelt", "raw_iron", "iron_ingot", quantity));
            }
            case "gold_ingot" -> {
                steps.add(new ChainStep("mine", "gold_ore", "raw_gold", quantity));
                steps.add(new ChainStep("smelt", "raw_gold", "gold_ingot", quantity));
            }
            case "iron_sword" -> {
                steps.add(new ChainStep("mine", "iron_ore", "raw_iron", 2));
                steps.add(new ChainStep("smelt", "raw_iron", "iron_ingot", 2));
                steps.add(new ChainStep("gather", "oak_log", "oak_planks", 1));
                steps.add(new ChainStep("craft", "iron_ingot+stick", "iron_sword", 1));
            }
            case "bread" -> {
                steps.add(new ChainStep("farm", "wheat_seeds", "wheat", quantity * 3));
                steps.add(new ChainStep("craft", "wheat", "bread", quantity));
            }
            case "cooked_beef" -> {
                steps.add(new ChainStep("gather", "cow", "raw_beef", quantity));
                steps.add(new ChainStep("smelt", "raw_beef", "cooked_beef", quantity));
            }
            case "stone" -> {
                steps.add(new ChainStep("mine", "cobblestone", "cobblestone", quantity));
                steps.add(new ChainStep("smelt", "cobblestone", "stone", quantity));
            }
            default -> steps.add(new ChainStep("gather", target, target, quantity));
        }
        return steps;
    }
}
