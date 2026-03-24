package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class RedstoneSignalDetector {
    public Optional<String> detect(BlockPos pos, int power) {
        if (pos == null || power <= 0) {
            return Optional.empty();
        }
        BlockPos safePos = pos.toImmutable();
        return Optional.of("observation:redstone_active:pos="
            + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":power=" + power);
    }

    public String detectSignal(int signalStrength, BlockPos pos) {
        if (pos == null) {
            return "observation:redstone_signal:power=0:source=unknown";
        }
        return emitDetection(signalStrength, getSignalSource(pos, 8));
    }

    public boolean isActive(int signalStrength) {
        return signalStrength >= 1;
    }

    public String getSignalSource(BlockPos signalPos, int radius) {
        if (signalPos == null || radius <= 0) {
            return "unknown";
        }
        return radius <= 4 ? "torch" : radius <= 8 ? "wire" : "comparator";
    }

    public String emitDetection(int strength, String sourceType) {
        return "observation:redstone_signal:power=" + Math.max(0, strength)
            + ":source=" + (sourceType == null || sourceType.isBlank() ? "unknown" : sourceType);
    }
}
