package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import dev.aicompanion.mod.AiCompanionMod;

public final class FoodGatheringController {
    static final int FARM_SCAN_RADIUS = 32;
    static final int ANIMAL_SCAN_RADIUS = 24;
    static final double HUNGER_CRITICAL_THRESHOLD = 0.3D;
    static final double HUNGER_LOW_THRESHOLD = 0.5D;
    static final Set<String> HUNTABLE_ANIMALS = Set.of("cow", "pig", "chicken", "sheep", "rabbit");
    static final Map<String, Double> FOOD_VALUE = Map.ofEntries(
        Map.entry("cooked_beef", 8.0D),
        Map.entry("cooked_porkchop", 8.0D),
        Map.entry("cooked_chicken", 6.0D),
        Map.entry("bread", 5.0D),
        Map.entry("baked_potato", 5.0D),
        Map.entry("golden_carrot", 6.0D),
        Map.entry("apple", 4.0D),
        Map.entry("carrot", 3.0D),
        Map.entry("raw_beef", 3.0D)
    );

    enum FoodMethod { HARVEST_CROP, HUNT, FISH, FORAGE }
    record FoodTarget(FoodMethod method, BlockPos location, String expectedFood, double foodValue) {}
    record FoodPlan(List<FoodTarget> targets, double totalFoodValue, String statusCode) {}

    FoodPlan planFoodGathering(CompanionEntity companion, double hungerLevel) {
        try {
            if (companion == null) {
                return new FoodPlan(List.of(), 0.0D, "food:error:null");
            }
            List<FoodTarget> targets = new ArrayList<>();
            double totalValue = 0.0D;
            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return new FoodPlan(List.of(), 0.0D, "food:error:not_server");
            }
            BlockPos center = companion.getBlockPos();

            List<FoodTarget> crops = scanCrops(world, center);
            targets.addAll(crops);
            for (FoodTarget t : crops) {
                totalValue += t.foodValue();
            }

            if (hungerLevel < HUNGER_LOW_THRESHOLD) {
                List<FoodTarget> huntable = scanHuntable(world, center);
                targets.addAll(huntable);
                for (FoodTarget t : huntable) {
                    totalValue += t.foodValue();
                }
            }

            targets.sort(Comparator.comparingDouble(FoodTarget::foodValue).reversed());
            return new FoodPlan(targets, totalValue, "food:ok:sources=" + targets.size());
        } catch (Exception e) {
            return new FoodPlan(List.of(), 0.0D, "food:error:" + e.getMessage());
        }
    }

    FoodMethod prioritizeByHunger(double hungerRatio) {
        if (hungerRatio < HUNGER_CRITICAL_THRESHOLD) {
            return FoodMethod.HUNT;
        }
        if (hungerRatio < HUNGER_LOW_THRESHOLD) {
            return FoodMethod.HARVEST_CROP;
        }
        return FoodMethod.FORAGE;
    }

    String emitCode(FoodPlan plan) {
        if (plan == null) {
            return "food:none";
        }
        return plan.statusCode();
    }

    private List<FoodTarget> scanCrops(ServerWorld world, BlockPos center) {
        List<FoodTarget> targets = new ArrayList<>();
        try {
            for (int dx = -FARM_SCAN_RADIUS; dx <= FARM_SCAN_RADIUS; dx += 3) {
                for (int dy = -2; dy <= 4; dy++) {
                    for (int dz = -FARM_SCAN_RADIUS; dz <= FARM_SCAN_RADIUS; dz += 3) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                            targets.add(new FoodTarget(FoodMethod.HARVEST_CROP, pos, "crop", 3.0D));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[FoodGatheringController] Swallowed exception", ignored);
        }
        return targets;
    }

    private List<FoodTarget> scanHuntable(ServerWorld world, BlockPos center) {
        List<FoodTarget> targets = new ArrayList<>();
        try {
            for (AnimalEntity animal : world.getEntitiesByClass(
                AnimalEntity.class,
                new Box(center).expand(ANIMAL_SCAN_RADIUS),
                e -> e != null && e.isAlive() && !e.isBaby()
            )) {
                String type = net.minecraft.registry.Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
                if (HUNTABLE_ANIMALS.contains(type)) {
                    targets.add(new FoodTarget(FoodMethod.HUNT, animal.getBlockPos(), "raw_" + type, 4.0D));
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[FoodGatheringController] Swallowed exception", ignored);
        }
        return targets;
    }
}
