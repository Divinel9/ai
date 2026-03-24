package dev.aicompanion.mod.gather;

import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;

final class UtilityIntegratorTick {
    static final int UTILITY_INTEGRATOR_INTERVAL = 20;
    static final int MAX_NBT_SIZE = 65536;

    String tick(long currentTick, ServerWorld world) {
        long tick = Math.max(0L, currentTick);
        return "utility:integrator:tick=" + tick + ":active=" + (tick % UTILITY_INTEGRATOR_INTERVAL == 0) + ":world=" + (world == null ? "no_world" : "ok");
    }

    String tick(long currentTick, ServerWorld world, Map<String, Integer> sharedResources, NbtCompound snapshot) {
        long tick = Math.max(0L, currentTick);
        int sharedCount = sharedResources == null ? 0 : sharedResources.size();
        NbtCompound safeSnapshot = sanitizeSnapshot(snapshot);
        return "utility:integrator:tick="
            + tick
            + ":active="
            + (tick % UTILITY_INTEGRATOR_INTERVAL == 0)
            + ":world="
            + (world == null ? "no_world" : "ok")
            + ":shared="
            + sharedCount
            + ":nbt="
            + safeSnapshot.getKeys().size();
    }

    NbtCompound sanitizeSnapshot(NbtCompound snapshot) {
        NbtCompound safeSnapshot = snapshot == null ? new NbtCompound() : snapshot.copy();
        if (!safeSnapshot.contains(UtilitySystemCodec.KEY_VERSION)) {
            safeSnapshot.putInt(UtilitySystemCodec.KEY_VERSION, UtilitySystemCodec.NBT_VERSION);
        }
        if (!safeSnapshot.contains(UtilitySystemCodec.KEY_USAGE)) {
            safeSnapshot.put(UtilitySystemCodec.KEY_USAGE, new NbtCompound());
        }
        if (!safeSnapshot.contains(UtilitySystemCodec.KEY_SHARED)) {
            safeSnapshot.put(UtilitySystemCodec.KEY_SHARED, new NbtCompound());
        }
        while (safeSnapshot.getKeys().size() > MAX_NBT_SIZE / 128) {
            String firstKey = safeSnapshot.getKeys().iterator().next();
            safeSnapshot.remove(firstKey);
        }
        return safeSnapshot;
    }
}
