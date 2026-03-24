package dev.aicompanion.mod.observation.sound;

import java.util.List;
import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class SoundSourceTracker {
    public static final int SOUND_TRACK_RANGE = 48;

    public List<SoundSource> trackSources(ServerWorld world, BlockPos listenerPos, int range) {
        if (world == null || listenerPos == null) {
            return List.of();
        }
        int safeRange = Math.max(1, range);
        return List.of(new SoundSource("ambient", "center", Math.min(safeRange, SOUND_TRACK_RANGE), listenerPos.toImmutable()));
    }

    static SoundSource trackSource(String type, BlockPos listenerPos, BlockPos sourcePos) {
        if (listenerPos == null || sourcePos == null) {
            return new SoundSource("unknown", "center", 0.0D, BlockPos.ORIGIN);
        }
        int dx = sourcePos.getX() - listenerPos.getX();
        int dz = sourcePos.getZ() - listenerPos.getZ();
        String direction;
        if (Math.abs(dx) > Math.abs(dz)) {
            direction = dx >= 0 ? "east" : "west";
        } else {
            direction = dz >= 0 ? "south" : "north";
        }
        return new SoundSource(type, direction, Math.sqrt(listenerPos.getSquaredDistance(sourcePos)), sourcePos);
    }

    public record SoundSource(String type, String direction, double distance, BlockPos pos) {
        public SoundSource {
            type = type == null || type.isBlank() ? "unknown" : type.toLowerCase(Locale.ROOT);
            direction = direction == null || direction.isBlank() ? "center" : direction.toLowerCase(Locale.ROOT);
            distance = Math.max(0.0D, distance);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        }
    }
}
