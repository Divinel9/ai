package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;

public record HotState(
    int x, int y, int z,
    String dimension, String dayPhase, String weather, String biome,
    int health, int maxHealth, int hunger,
    String currentSkill, float skillProgress,
    String lastFailureCode, String lastFailureSummary,
    int nearbyHostileCount, String nearestThreat,
    String inventorySummary, int freeSlots, int reservedSlots, int foodCount,
    String destination, String stuckPhase, int stuckTicks,
    int ownerX, int ownerY, int ownerZ, String ownerFacing
) {
    /**
     * Captures the hot state from a companion entity and its runtime blackboard.
     * This must be CHEAP (under 0.1ms) — uses only cached/pre-computed values.
     */
    public static HotState capture(CompanionEntity companion, RuntimeBlackboard bb) {
        BlockPos pos = companion.getBlockPos();
        World world = companion.getWorld();

        String dimension = world.getRegistryKey().getValue().toString();
        String dayPhase = computeDayPhase(world);
        String weather = computeWeather(world);
        String biome = computeBiome(companion);

        int hp = (int) companion.getHealth();
        int maxHp = (int) companion.getMaxHealth();

        CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
        int hunger = perception != null ? perception.companionFoodLevel() : -1; // -1 = unknown, not "full"

        String currentSkill = bb.currentSkillName();
        float skillProgress = bb.currentSkillProgress();
        String lastFailureCode = bb.lastFailureCode();
        String lastFailureSummary = bb.lastFailureSummary();

        int nearbyHostileCount = perception != null ? perception.nearbyHostileCount() : 0;
        String nearestThreat = extractNearestThreat(perception);

        String inventorySummary = buildInventorySummary(companion);
        int freeSlots = computeFreeSlots(companion);
        int reservedSlots = bb.reservedSlots();
        int foodCnt = computeFoodCount(companion);

        String destination = bb.destination();
        String stuckPhase = bb.stuckPhase();
        int stuckTicks = bb.stuckTicks();

        // Owner (player) position and facing direction
        var owner = companion.getOwnerPlayer();
        int ownerX = owner != null ? owner.getBlockPos().getX() : pos.getX();
        int ownerY = owner != null ? owner.getBlockPos().getY() : pos.getY();
        int ownerZ = owner != null ? owner.getBlockPos().getZ() : pos.getZ();
        String ownerFacing = owner != null ? owner.getHorizontalFacing().getName() : "north";

        return new HotState(
            pos.getX(), pos.getY(), pos.getZ(),
            dimension, dayPhase, weather, biome,
            hp, maxHp, hunger,
            currentSkill, skillProgress,
            lastFailureCode, lastFailureSummary,
            nearbyHostileCount, nearestThreat,
            inventorySummary, freeSlots, reservedSlots, foodCnt,
            destination, stuckPhase, stuckTicks,
            ownerX, ownerY, ownerZ, ownerFacing
        );
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("z", z);
        json.addProperty("dimension", dimension);
        json.addProperty("dayPhase", dayPhase);
        json.addProperty("weather", weather);
        json.addProperty("biome", biome);
        json.addProperty("health", health);
        json.addProperty("maxHealth", maxHealth);
        json.addProperty("hunger", hunger);
        json.addProperty("currentSkill", currentSkill);
        json.addProperty("skillProgress", skillProgress);
        json.addProperty("lastFailureCode", lastFailureCode);
        json.addProperty("lastFailureSummary", lastFailureSummary);
        json.addProperty("nearbyHostileCount", nearbyHostileCount);
        json.addProperty("nearestThreat", nearestThreat);
        json.addProperty("inventorySummary", inventorySummary);
        json.addProperty("freeSlots", freeSlots);
        json.addProperty("reservedSlots", reservedSlots);
        json.addProperty("foodCount", foodCount);
        json.addProperty("destination", destination);
        json.addProperty("stuckPhase", stuckPhase);
        json.addProperty("stuckTicks", stuckTicks);
        json.addProperty("ownerX", ownerX);
        json.addProperty("ownerY", ownerY);
        json.addProperty("ownerZ", ownerZ);
        json.addProperty("ownerFacing", ownerFacing);
        return json;
    }

    private static String computeDayPhase(World world) {
        long timeOfDay = Math.floorMod(world.getTimeOfDay(), 24000L);
        if (timeOfDay < 6000L) return "morning";
        if (timeOfDay < 12000L) return "afternoon";
        if (timeOfDay < 13000L) return "sunset";
        if (timeOfDay < 23000L) return "night";
        return "dawn";
    }

    private static String computeWeather(World world) {
        if (world.isThundering()) return "thunder";
        if (world.isRaining()) return "rain";
        return "clear";
    }

    private static String computeBiome(CompanionEntity companion) {
        try {
            return companion.getWorld()
                .getBiome(companion.getBlockPos())
                .getKey()
                .map(key -> key.getValue().getPath())
                .orElse("unknown");
        } catch (Exception e) {
            return "unknown";
        }
    }

    private static String extractNearestThreat(CompanionPerceptionSnapshot perception) {
        if (perception == null || perception.nearbyHostileCount() == 0) {
            return "none";
        }
        if (perception.nearbyEntities() != null && !perception.nearbyEntities().isEmpty()) {
            for (String entity : perception.nearbyEntities()) {
                String lower = entity.toLowerCase(java.util.Locale.ROOT);
                if (lower.contains("zombie") || lower.contains("skeleton") || lower.contains("creeper")
                    || lower.contains("spider") || lower.contains("enderman") || lower.contains("witch")
                    || lower.contains("pillager") || lower.contains("vindicator") || lower.contains("phantom")
                    || lower.contains("drowned") || lower.contains("blaze") || lower.contains("warden")
                    || lower.contains("hostile")) {
                    return entity;
                }
            }
        }
        return "hostile_nearby";
    }

    private static String buildInventorySummary(CompanionEntity companion) {
        try {
            StringBuilder sb = new StringBuilder();

            // Equipped items section
            String equipped = buildEquippedSection(companion);
            if (!equipped.isEmpty()) {
                sb.append("[equipped] ").append(equipped);
            }

            // Inventory items section
            InventoryController inv = companion.getInventoryController();
            Map<String, Integer> counts = inv.snapshotStoredItemCounts();
            if (counts.isEmpty() && sb.isEmpty()) {
                return "empty";
            }

            // Separate food, tools with durability, and other items
            StringBuilder foodSb = new StringBuilder();
            StringBuilder toolSb = new StringBuilder();
            StringBuilder otherSb = new StringBuilder();
            int foodShown = 0;
            int toolShown = 0;
            int otherShown = 0;

            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                String name = entry.getKey();
                int count = entry.getValue();
                if (isFoodItem(name)) {
                    if (foodShown > 0) foodSb.append(", ");
                    foodSb.append(name).append(":").append(count);
                    foodShown++;
                } else if (isToolOrWeapon(name)) {
                    if (toolShown > 0) toolSb.append(", ");
                    toolSb.append(name).append(":").append(count);
                    toolShown++;
                } else {
                    if (otherShown < 10) {
                        if (otherShown > 0) otherSb.append(", ");
                        otherSb.append(name).append(":").append(count);
                    }
                    otherShown++;
                }
            }

            if (!sb.isEmpty() && (!counts.isEmpty())) {
                sb.append(" | ");
            }

            if (foodShown > 0) {
                sb.append("[food] ").append(foodSb);
            }
            if (toolShown > 0) {
                if (foodShown > 0) sb.append(" | ");
                sb.append("[tools] ").append(toolSb);
            }
            if (otherShown > 0) {
                if (foodShown > 0 || toolShown > 0) sb.append(" | ");
                sb.append(otherSb);
                if (otherShown > 10) {
                    sb.append(" (+").append(otherShown - 10).append(" more)");
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "unavailable";
        }
    }

    private static String buildEquippedSection(CompanionEntity companion) {
        try {
            StringBuilder sb = new StringBuilder();
            // Main hand
            ItemStack mainHand = companion.getMainHandStack();
            if (mainHand != null && !mainHand.isEmpty()) {
                sb.append("hand=").append(itemDescription(mainHand));
            }
            // Armor
            for (ItemStack armor : companion.getArmorItems()) {
                if (armor != null && !armor.isEmpty()) {
                    if (!sb.isEmpty()) sb.append(", ");
                    sb.append(itemDescription(armor));
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static String itemDescription(ItemStack stack) {
        String name = stack.getItem().toString();
        if (stack.isDamageable()) {
            int maxDmg = stack.getMaxDamage();
            int remaining = maxDmg - stack.getDamage();
            int pct = maxDmg > 0 ? (remaining * 100 / maxDmg) : 100;
            return name + "(" + pct + "%)";
        }
        return name;
    }

    private static boolean isToolOrWeapon(String itemId) {
        return itemId.contains("sword") || itemId.contains("axe") || itemId.contains("pickaxe")
            || itemId.contains("shovel") || itemId.contains("hoe") || itemId.contains("bow")
            || itemId.contains("crossbow") || itemId.contains("trident") || itemId.contains("shield")
            || itemId.contains("shears") || itemId.contains("fishing_rod") || itemId.contains("flint_and_steel");
    }

    private static int computeFreeSlots(CompanionEntity companion) {
        try {
            return companion.getInventoryController().estimatedFreeCapacity();
        } catch (Exception e) {
            return 0;
        }
    }

    private static int computeFoodCount(CompanionEntity companion) {
        try {
            InventoryController inv = companion.getInventoryController();
            Map<String, Integer> counts = inv.snapshotStoredItemCounts();
            int food = 0;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (isFoodItem(entry.getKey())) {
                    food += entry.getValue();
                }
            }
            return food;
        } catch (Exception e) {
            return 0;
        }
    }

    // TODO: Replace string-matching isFoodItem with Item.getFoodComponent() check via registry lookup.
    private static boolean isFoodItem(String itemId) {
        return itemId.contains("apple") || itemId.contains("bread") || itemId.contains("steak")
            || itemId.contains("porkchop") || itemId.contains("chicken") || itemId.contains("mutton")
            || itemId.contains("salmon") || itemId.contains("cod") || itemId.contains("carrot")
            || itemId.contains("potato") || itemId.contains("beetroot") || itemId.contains("melon")
            || itemId.contains("cookie") || itemId.contains("pie") || itemId.contains("stew")
            || itemId.contains("rabbit") || itemId.contains("berry") || itemId.contains("dried_kelp")
            || itemId.contains("cooked_beef") || itemId.contains("golden_apple")
            || itemId.contains("enchanted_golden_apple") || itemId.contains("mushroom_stew")
            || itemId.contains("suspicious_stew") || itemId.contains("pumpkin_pie")
            || itemId.contains("honey_bottle") || itemId.contains("sweet_berries")
            || itemId.contains("glow_berries") || itemId.contains("baked_potato")
            || itemId.contains("cooked_chicken") || itemId.contains("cooked_mutton")
            || itemId.contains("cooked_rabbit") || itemId.contains("cooked_salmon")
            || itemId.contains("cooked_cod") || itemId.contains("rabbit_stew")
            || itemId.contains("beetroot_soup") || itemId.contains("melon_slice")
            || itemId.equals("cake");
    }
}
