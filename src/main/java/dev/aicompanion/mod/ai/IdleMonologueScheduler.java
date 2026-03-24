package dev.aicompanion.mod.ai;

import java.util.Optional;
import java.util.Random;

public final class IdleMonologueScheduler {
    static final int MONOLOGUE_INTERVAL_TICKS = 2400;
    static final double MONOLOGUE_CHANCE = 0.15D;
    static final String[] MONOLOGUE_CODES = {
        "idle:monologue:variant_1",
        "idle:monologue:variant_2",
        "idle:monologue:variant_3",
        "idle:monologue:variant_4",
        "idle:monologue:variant_5",
        "idle:monologue:variant_6",
        "idle:monologue:variant_7",
        "idle:monologue:variant_8"
    };

    private long lastMonologueTick = Long.MIN_VALUE;

    public Optional<String> tryScheduleMonologue(long currentTick, Random random) {
        if (currentTick - this.lastMonologueTick < MONOLOGUE_INTERVAL_TICKS) {
            return Optional.empty();
        }
        Random safeRandom = random == null ? new Random(0L) : random;
        if (safeRandom.nextDouble() >= MONOLOGUE_CHANCE) {
            return Optional.empty();
        }
        this.lastMonologueTick = currentTick;
        return Optional.of(MONOLOGUE_CODES[safeRandom.nextInt(MONOLOGUE_CODES.length)]);
    }

    public static boolean isSuppressed(boolean inConversation, boolean inCombat) {
        return inConversation || inCombat;
    }
}
