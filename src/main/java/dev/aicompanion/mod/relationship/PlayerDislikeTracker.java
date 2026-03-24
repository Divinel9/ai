package dev.aicompanion.mod.relationship;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class PlayerDislikeTracker {
    private static final String DISLIKES_KEY = "player_dislikes";
    static final int MAX_DISLIKE_ENTRIES = 30;
    static final long DISLIKE_DECAY_TICKS = 48000L;
    static final String WARNING_MILD = "dislike.mild";
    static final String WARNING_ANNOYED = "dislike.annoyed";
    static final String WARNING_ANGRY = "dislike.angry";

    private final ConcurrentMap<UUID, LinkedHashSet<String>> dislikesByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, DislikeRecord> globalDislikes = new ConcurrentHashMap<>();

    public void recordDislike(UUID playerUuid, String canonicalId) {
        if (playerUuid == null || canonicalId == null || canonicalId.isBlank()) {
            return;
        }
        LinkedHashSet<String> dislikes = this.dislikesByPlayer.computeIfAbsent(playerUuid, ignored -> new LinkedHashSet<>());
        dislikes.remove(canonicalId);
        dislikes.add(canonicalId);
        while (dislikes.size() > MAX_DISLIKE_ENTRIES) {
            dislikes.remove(dislikes.iterator().next());
        }
    }

    public boolean isDisliked(UUID playerUuid, String canonicalId) {
        return getDislikes(playerUuid).contains(canonicalId);
    }

    public Set<String> getDislikes(UUID playerUuid) {
        LinkedHashSet<String> dislikes = this.dislikesByPlayer.get(playerUuid);
        return dislikes == null ? Set.of() : Set.copyOf(dislikes);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound root = new NbtCompound();
        this.dislikesByPlayer.forEach((playerUuid, dislikes) -> {
            NbtCompound playerTag = new NbtCompound();
            int index = 0;
            for (String dislike : dislikes) {
                playerTag.putString("entry_" + index++, dislike);
            }
            root.put(playerUuid.toString(), playerTag);
        });
        nbt.put(DISLIKES_KEY, root);
    }

    public void readNbt(NbtCompound nbt) {
        this.dislikesByPlayer.clear();
        if (nbt == null || !nbt.contains(DISLIKES_KEY)) {
            return;
        }
        NbtCompound root = nbt.getCompound(DISLIKES_KEY);
        for (String playerKey : root.getKeys()) {
            try {
                UUID playerUuid = UUID.fromString(playerKey);
                LinkedHashSet<String> dislikes = new LinkedHashSet<>();
                NbtCompound playerTag = root.getCompound(playerKey);
                for (String entryKey : playerTag.getKeys()) {
                    dislikes.add(playerTag.getString(entryKey));
                }
                this.dislikesByPlayer.put(playerUuid, dislikes);
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in dislike tracker NBT: {}", playerKey, exception);
            }
        }
    }

    public void recordDislike(String actionType, double trustPenalty) {
        if (actionType == null || actionType.isBlank()) {
            return;
        }
        DislikeRecord current = this.globalDislikes.get(actionType);
        int nextCount = current == null ? 1 : current.repeatCount() + 1;
        this.globalDislikes.put(actionType, new DislikeRecord(trustPenalty, nextCount, System.currentTimeMillis() / 50L));
    }

    public String getDislikeWarningCode(String actionType, int repeatCount) {
        int effectiveCount = repeatCount;
        if (actionType != null && this.globalDislikes.containsKey(actionType)) {
            effectiveCount = Math.max(repeatCount, this.globalDislikes.get(actionType).repeatCount());
        }
        if (effectiveCount >= 5) {
            return WARNING_ANGRY;
        }
        if (effectiveCount >= 3) {
            return WARNING_ANNOYED;
        }
        return WARNING_MILD;
    }

    private record DislikeRecord(double trustPenalty, int repeatCount, long recordedTick) {
    }
}
