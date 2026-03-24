package dev.aicompanion.mod.observation.sound;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class SoundDetector {
    public static final int MAX_SOUND_RANGE = 32;
    private static final Set<String> EXTENDED_SOUND_TYPES = Set.of("door_open", "chest_open", "anvil", "bell");

    public Optional<SoundEvent> detectSound(String soundType, double distance) {
        if (soundType == null || soundType.isBlank() || distance >= MAX_SOUND_RANGE) {
            return Optional.empty();
        }
        return Optional.of(new SoundEvent(soundType.toLowerCase(Locale.ROOT), distance, assessThreat(soundType)));
    }

    public Optional<String> detectExtendedSound(String soundType, BlockPos origin, BlockPos sourcePos) {
        if (soundType == null || soundType.isBlank() || origin == null || sourcePos == null) {
            return Optional.empty();
        }
        String normalized = soundType.toLowerCase(Locale.ROOT);
        if (!EXTENDED_SOUND_TYPES.contains(normalized)) {
            return Optional.empty();
        }
        double distance = Math.sqrt(origin.getSquaredDistance(sourcePos));
        if (distance >= MAX_SOUND_RANGE) {
            return Optional.empty();
        }
        return Optional.of("observation:sound:type=" + normalized
            + ":direction=" + estimateDirection(origin, sourcePos)
            + ":distance=" + String.format(Locale.ROOT, "%.1f", distance));
    }

    public SoundThreat assessThreat(String soundType) {
        String normalized = soundType == null ? "" : soundType.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "explosion" -> SoundThreat.HIGH;
            case "mining" -> SoundThreat.MEDIUM;
            default -> SoundThreat.LOW;
        };
    }

    public String estimateDirection(BlockPos origin, BlockPos sourcePos) {
        int dx = sourcePos.getX() - origin.getX();
        int dz = sourcePos.getZ() - origin.getZ();
        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
            return "center";
        }
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx > 0 ? "east" : "west";
        }
        return dz > 0 ? "south" : "north";
    }

    public enum SoundThreat {
        LOW,
        MEDIUM,
        HIGH
    }

    public record SoundEvent(String type, double distance, SoundThreat threat) {
    }
}
