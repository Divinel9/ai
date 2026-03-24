package dev.aicompanion.mod.relationship;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class PlayerPreferenceTracker {
    private static final String PREFERENCES_KEY = "player_preferences";
    static final int MAX_TRACKED_ITEMS = 50;

    private final Map<UUID, LinkedHashMap<String, Integer>> preferencesByPlayer = new LinkedHashMap<>();

    public void recordRequest(UUID playerUuid, String canonicalItemId) {
        if (playerUuid == null || canonicalItemId == null || canonicalItemId.isBlank()) {
            return;
        }
        LinkedHashMap<String, Integer> counts = this.preferencesByPlayer.computeIfAbsent(playerUuid, ignored -> new LinkedHashMap<>());
        counts.put(canonicalItemId, counts.getOrDefault(canonicalItemId, 0) + 1);
        trimLowestPreference(counts);
    }

    public List<Map.Entry<String, Integer>> getTopPreferences(UUID playerUuid, int limit) {
        LinkedHashMap<String, Integer> counts = this.preferencesByPlayer.get(playerUuid);
        if (counts == null || limit <= 0) {
            return List.of();
        }
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .limit(limit)
            .map(entry -> Map.entry(entry.getKey(), entry.getValue()))
            .toList();
    }

    public int getRequestCount(UUID playerUuid, String canonicalItemId) {
        LinkedHashMap<String, Integer> counts = this.preferencesByPlayer.get(playerUuid);
        return counts == null ? 0 : counts.getOrDefault(canonicalItemId, 0);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound root = new NbtCompound();
        this.preferencesByPlayer.forEach((playerUuid, counts) -> {
            NbtCompound playerTag = new NbtCompound();
            counts.forEach(playerTag::putInt);
            root.put(playerUuid.toString(), playerTag);
        });
        nbt.put(PREFERENCES_KEY, root);
    }

    public void readNbt(NbtCompound nbt) {
        this.preferencesByPlayer.clear();
        if (nbt == null || !nbt.contains(PREFERENCES_KEY)) {
            return;
        }
        NbtCompound root = nbt.getCompound(PREFERENCES_KEY);
        for (String playerKey : root.getKeys()) {
            try {
                UUID playerUuid = UUID.fromString(playerKey);
                NbtCompound playerTag = root.getCompound(playerKey);
                LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
                for (String itemKey : playerTag.getKeys()) {
                    counts.put(itemKey, playerTag.getInt(itemKey));
                }
                this.preferencesByPlayer.put(playerUuid, counts);
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in preference tracker NBT: {}", playerKey, exception);
            }
        }
    }

    private void trimLowestPreference(LinkedHashMap<String, Integer> counts) {
        if (counts.size() <= MAX_TRACKED_ITEMS) {
            return;
        }
        String lowestKey = new ArrayList<>(counts.entrySet()).stream()
            .min(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey)
            .orElse("");
        if (!lowestKey.isBlank()) {
            counts.remove(lowestKey);
        }
    }
}
