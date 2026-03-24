package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class RareResourceCollector {
    static final Set<String> NETHER_RARES = Set.of("blaze_rod", "ghast_tear", "magma_cream", "wither_skeleton_skull");
    static final Set<String> END_RARES = Set.of("ender_pearl", "shulker_shell", "elytra", "dragon_breath");
    static final Set<String> OVERWORLD_RARES = Set.of("trident", "heart_of_the_sea", "totem_of_undying", "enchanted_golden_apple");
    static final Map<String, Double> RARITY_SCORES = Map.ofEntries(
        Map.entry("elytra", 1.0D),
        Map.entry("dragon_breath", 0.95D),
        Map.entry("nether_star", 0.98D),
        Map.entry("wither_skeleton_skull", 0.85D),
        Map.entry("totem_of_undying", 0.9D),
        Map.entry("heart_of_the_sea", 0.88D),
        Map.entry("trident", 0.8D),
        Map.entry("blaze_rod", 0.5D),
        Map.entry("ender_pearl", 0.4D),
        Map.entry("ghast_tear", 0.6D),
        Map.entry("shulker_shell", 0.7D)
    );

    record RareTarget(String resource, String dimension, double rarity, double risk, String acquisitionMethod) {}
    record RarePlan(List<RareTarget> targets, String requiredDimension, String statusCode) {}

    RarePlan planCollection(CompanionEntity companion, String targetResource) {
        try {
            if (companion == null || targetResource == null) {
                return new RarePlan(List.of(), "", "rare:error:null");
            }
            String lower = targetResource.toLowerCase(Locale.ROOT);
            String dimension = identifyDimension(lower);
            double rarity = RARITY_SCORES.getOrDefault(lower, 0.5D);
            double risk = estimateRisk(lower);
            String method = determineMethod(lower);
            List<RareTarget> targets = new ArrayList<>();
            targets.add(new RareTarget(lower, dimension, rarity, risk, method));
            return new RarePlan(targets, dimension, "rare:ok:resource=" + lower + ":dim=" + dimension);
        } catch (Exception e) {
            return new RarePlan(List.of(), "", "rare:error:" + e.getMessage());
        }
    }

    boolean isInCorrectDimension(CompanionEntity companion, String resource) {
        try {
            if (companion == null || resource == null) {
                return false;
            }
            String required = identifyDimension(resource.toLowerCase(Locale.ROOT));
            World world = companion.getWorld();
            String current = world.getRegistryKey().getValue().getPath();
            return required.equals(current) || required.equals("any");
        } catch (Exception e) {
            return false;
        }
    }

    double getRarity(String resource) {
        if (resource == null) {
            return 0.0D;
        }
        return RARITY_SCORES.getOrDefault(resource.toLowerCase(Locale.ROOT), 0.5D);
    }

    String emitCode(RarePlan plan) {
        if (plan == null) {
            return "rare:none";
        }
        return plan.statusCode();
    }

    private String identifyDimension(String resource) {
        if (NETHER_RARES.contains(resource)) return "the_nether";
        if (END_RARES.contains(resource)) return "the_end";
        if (OVERWORLD_RARES.contains(resource)) return "overworld";
        return "any";
    }

    private double estimateRisk(String resource) {
        if (NETHER_RARES.contains(resource)) return 0.7D;
        if (END_RARES.contains(resource)) return 0.8D;
        return 0.4D;
    }

    private String determineMethod(String resource) {
        return switch (resource) {
            case "blaze_rod" -> "kill_blaze";
            case "ghast_tear" -> "kill_ghast";
            case "ender_pearl" -> "kill_enderman";
            case "shulker_shell" -> "kill_shulker";
            case "elytra" -> "loot_end_ship";
            case "trident" -> "kill_drowned";
            case "totem_of_undying" -> "kill_evoker";
            case "heart_of_the_sea" -> "find_treasure";
            default -> "gather";
        };
    }
}
