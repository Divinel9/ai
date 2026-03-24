package dev.aicompanion.mod.relationship;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class LastInteractionTracker {
    private static final String LAST_INTERACTION_KEY = "last_interactions";
    public static final long LONG_ABSENCE_THRESHOLD = 24_000L;
    static final int MAX_DAILY_INTERACTIONS = 100;
    static final long DAY_TICKS = 24000L;
    static final double FIRST_INTERACTION_BONUS = 3.0D;
    static final double DIMINISHING_FACTOR = 0.8D;

    private final Map<UUID, Long> lastInteractionByPlayer = new LinkedHashMap<>();
    private final Map<Long, List<DailyInteraction>> dailyInteractions = new LinkedHashMap<>();

    public void recordInteraction(UUID playerUuid, long gameTick) {
        if (playerUuid == null || gameTick < 0L) {
            return;
        }
        this.lastInteractionByPlayer.put(playerUuid, gameTick);
    }

    public long getTicksSinceLastInteraction(UUID playerUuid, long currentTick) {
        Long lastTick = playerUuid == null ? null : this.lastInteractionByPlayer.get(playerUuid);
        if (lastTick == null || currentTick < lastTick) {
            return Long.MAX_VALUE;
        }
        return currentTick - lastTick;
    }

    public boolean isLongAbsence(UUID playerUuid, long currentTick) {
        return getTicksSinceLastInteraction(playerUuid, currentTick) >= LONG_ABSENCE_THRESHOLD;
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound tag = new NbtCompound();
        this.lastInteractionByPlayer.forEach((playerUuid, gameTick) -> tag.putLong(playerUuid.toString(), gameTick));
        nbt.put(LAST_INTERACTION_KEY, tag);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastInteractionByPlayer.clear();
        if (nbt == null || !nbt.contains(LAST_INTERACTION_KEY)) {
            return;
        }
        NbtCompound tag = nbt.getCompound(LAST_INTERACTION_KEY);
        for (String key : tag.getKeys()) {
            try {
                this.lastInteractionByPlayer.put(UUID.fromString(key), tag.getLong(key));
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in interaction tracker NBT: {}", key, exception);
            }
        }
    }

    public void recordDailyInteraction(String interactionType, long gameTick) {
        long day = Math.max(0L, gameTick / DAY_TICKS);
        List<DailyInteraction> interactions = this.dailyInteractions.computeIfAbsent(day, ignored -> new ArrayList<>());
        interactions.add(new DailyInteraction(interactionType == null ? "interaction.unknown" : interactionType, gameTick));
        while (interactions.size() > MAX_DAILY_INTERACTIONS) {
            interactions.remove(0);
        }
    }

    public double getDailyInteractionBonus(int interactionCount) {
        if (interactionCount <= 0) {
            return 0.0D;
        }
        double bonus = FIRST_INTERACTION_BONUS;
        for (int i = 1; i < interactionCount; i++) {
            bonus += FIRST_INTERACTION_BONUS * Math.pow(DIMINISHING_FACTOR, i);
        }
        return bonus;
    }

    public int getDailyInteractionCount(long gameTick) {
        long day = Math.max(0L, gameTick / DAY_TICKS);
        return this.dailyInteractions.getOrDefault(day, List.of()).size();
    }

    private record DailyInteraction(String interactionType, long gameTick) {
    }
}
