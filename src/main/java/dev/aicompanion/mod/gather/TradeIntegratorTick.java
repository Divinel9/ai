package dev.aicompanion.mod.gather;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;

final class TradeIntegratorTick {
    static final int SUBSYSTEM_COUNT = 60;
    static final int STAGGER_OFFSET = 2;
    static final double TICK_BUDGET_MS = 2.0D;
    static final boolean ERROR_ISOLATE = true;
    static final int TRADE_INTEGRATOR_INTERVAL = 20;

    String tick(long currentTick, ServerWorld world) {
        long normalizedTick = Math.max(0L, currentTick);
        boolean active = normalizedTick % TRADE_INTEGRATOR_INTERVAL == 0;
        String worldState = world == null ? "no_world" : "ok";
        int subsystem = (int) Math.floorMod(normalizedTick / Math.max(1, TRADE_INTEGRATOR_INTERVAL), SUBSYSTEM_COUNT);
        return "trade:integrator:tick=" + normalizedTick
            + ":active=" + active
            + ":world=" + worldState;
    }

    NbtCompound sanitizeSnapshot(NbtCompound snapshot) {
        NbtCompound safeSnapshot = snapshot == null ? new NbtCompound() : snapshot.copy();
        if (!safeSnapshot.contains("trade_prices")) {
            safeSnapshot.put("trade_prices", new NbtCompound());
        }
        if (!safeSnapshot.contains("trade_history")) {
            safeSnapshot.put("trade_history", new NbtCompound());
        }
        if (!safeSnapshot.contains("event")) {
            safeSnapshot.putString("event", "none");
        }
        return safeSnapshot;
    }

    String emitNbtCode(NbtCompound snapshot) {
        NbtCompound safeSnapshot = sanitizeSnapshot(snapshot);
        return "trade:integrator_nbt:prices="
            + safeSnapshot.getCompound("trade_prices").getKeys().size()
            + ":history="
            + safeSnapshot.getCompound("trade_history").getKeys().size();
    }
}
