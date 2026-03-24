package dev.aicompanion.mod.gather;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalNightShelter {
    static final long NIGHT_START_TICK = 13000L;
    static final int SHELTER_LIGHT_MIN = 7;
    static final double SHELTER_PRIORITY = 0.5D;

    boolean ensureNightShelter(BlockPos penPos, ServerWorld world, long worldTime) {
        if (penPos == null) {
            return false;
        }
        long normalizedTime = Math.floorMod(worldTime, 24000L);
        boolean night = normalizedTime >= NIGHT_START_TICK;
        boolean storm = world != null && (world.isRaining() || world.isThundering());
        return night || storm;
    }

    boolean isShelterPreferred(int lightLevel, int freeCapacity) {
        return lightLevel >= SHELTER_LIGHT_MIN && freeCapacity > 0;
    }

    String emitCode(BlockPos penPos, boolean shelterNeeded) {
        BlockPos origin = penPos == null ? BlockPos.ORIGIN : penPos;
        return "animal:night_shelter:pos="
            + origin.getX() + "," + origin.getY() + "," + origin.getZ()
            + ":needed=" + shelterNeeded;
    }
}
