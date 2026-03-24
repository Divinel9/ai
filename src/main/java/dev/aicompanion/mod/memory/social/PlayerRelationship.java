package dev.aicompanion.mod.memory.social;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class PlayerRelationship {
    public static final float RELATIONSHIP_DECAY = 0.001F;
    private static final String SCORES_KEY = "RelationshipScores";
    private final Map<String, Float> scores = new HashMap<>();

    public void clear() {
        this.scores.clear();
    }

    public void updateRelationship(String playerUuid, float delta) {
        if (playerUuid == null || playerUuid.isBlank()) {
            return;
        }
        float current = this.scores.getOrDefault(playerUuid, 0.5F);
        this.scores.put(playerUuid, clamp(current + delta));
    }

    public float getRelationship(String playerUuid) {
        if (playerUuid == null || playerUuid.isBlank()) {
            return 0.5F;
        }
        return this.scores.getOrDefault(playerUuid, 0.5F);
    }

    public void decayAll() {
        this.scores.replaceAll((ignored, score) -> clamp(score - RELATIONSHIP_DECAY));
    }

    public boolean isEmpty() {
        return this.scores.isEmpty();
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound scoresNbt = new NbtCompound();
        this.scores.forEach(scoresNbt::putFloat);
        nbt.put(SCORES_KEY, scoresNbt);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.scores.clear();
        if (nbt == null || !nbt.contains(SCORES_KEY)) {
            return;
        }
        NbtCompound scoresNbt = nbt.getCompound(SCORES_KEY);
        for (String key : scoresNbt.getKeys()) {
            this.scores.put(key, scoresNbt.getFloat(key));
        }
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
