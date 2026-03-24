package dev.aicompanion.mod.relationship;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class PlayerActivityTracker {
    private static final String ACTIVITIES_KEY = "player_activities";
    static final double ACTIVITY_BUILD_BONUS = 1.5D;
    static final double ACTIVITY_COMBAT_BONUS = 2.0D;
    static final double ACTIVITY_EXPLORE_BONUS = 1.0D;

    private final Map<UUID, LinkedHashMap<String, Integer>> activitiesByPlayer = new LinkedHashMap<>();

    public void recordActivity(UUID playerUuid, String activityType) {
        if (playerUuid == null || activityType == null || activityType.isBlank()) {
            return;
        }
        LinkedHashMap<String, Integer> counts = this.activitiesByPlayer.computeIfAbsent(playerUuid, ignored -> new LinkedHashMap<>());
        counts.put(activityType, counts.getOrDefault(activityType, 0) + 1);
    }

    public Optional<String> getDominantActivity(UUID playerUuid) {
        LinkedHashMap<String, Integer> counts = this.activitiesByPlayer.get(playerUuid);
        if (counts == null || counts.isEmpty()) {
            return Optional.empty();
        }
        return counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey);
    }

    public Map<String, Integer> getActivityCounts(UUID playerUuid) {
        LinkedHashMap<String, Integer> counts = this.activitiesByPlayer.get(playerUuid);
        return counts == null ? Map.of() : Map.copyOf(counts);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound root = new NbtCompound();
        this.activitiesByPlayer.forEach((playerUuid, counts) -> {
            NbtCompound playerTag = new NbtCompound();
            counts.forEach(playerTag::putInt);
            root.put(playerUuid.toString(), playerTag);
        });
        nbt.put(ACTIVITIES_KEY, root);
    }

    public void readNbt(NbtCompound nbt) {
        this.activitiesByPlayer.clear();
        if (nbt == null || !nbt.contains(ACTIVITIES_KEY)) {
            return;
        }
        NbtCompound root = nbt.getCompound(ACTIVITIES_KEY);
        for (String playerKey : root.getKeys()) {
            try {
                UUID playerUuid = UUID.fromString(playerKey);
                LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
                NbtCompound playerTag = root.getCompound(playerKey);
                for (String activityKey : playerTag.getKeys()) {
                    counts.put(activityKey, playerTag.getInt(activityKey));
                }
                this.activitiesByPlayer.put(playerUuid, counts);
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in activity tracker NBT: {}", playerKey, exception);
            }
        }
    }

    public double getActivityRelationshipBonus(String activityType) {
        return switch (activityType == null ? "" : activityType) {
            case "building", "build" -> ACTIVITY_BUILD_BONUS;
            case "combat", "fight" -> ACTIVITY_COMBAT_BONUS;
            case "explore", "exploration" -> ACTIVITY_EXPLORE_BONUS;
            default -> 0.0D;
        };
    }
}
