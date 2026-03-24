package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.zip.CRC32;

/**
 * Detects and handles corrupted NBT data using checksum validation.
 * Provides backup/restore functionality before risky reads.
 */
public final class NbtCorruptionDetector {
    private static final String CHECKSUM_KEY = "DataChecksum";

    private NbtCorruptionDetector() {}

    /**
     * Compute a CRC32 checksum for the given NBT compound's string representation.
     */
    public static long computeChecksum(NbtCompound nbt) {
        if (nbt == null) {
            return 0L;
        }
        CRC32 crc = new CRC32();
        // Create a copy without the checksum key itself to avoid self-reference
        NbtCompound copy = nbt.copy();
        copy.remove(CHECKSUM_KEY);
        byte[] data = copy.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        crc.update(data);
        return crc.getValue();
    }

    /**
     * Write a checksum into the NBT compound for later validation.
     */
    public static void writeChecksum(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        long checksum = computeChecksum(nbt);
        nbt.putLong(CHECKSUM_KEY, checksum);
    }

    /**
     * Validate the checksum stored in the NBT compound.
     *
     * @return true if the checksum matches or no checksum is stored
     */
    public static boolean validateChecksum(NbtCompound nbt) {
        if (nbt == null) {
            return false;
        }
        if (!nbt.contains(CHECKSUM_KEY)) {
            // No checksum stored; treat as valid (pre-checksum data)
            return true;
        }
        long stored = nbt.getLong(CHECKSUM_KEY);
        long computed = computeChecksum(nbt);
        if (stored != computed) {
            AiCompanionMod.LOGGER.warn("NbtCorruptionDetector: checksum mismatch! stored={} computed={}",
                stored, computed);
            return false;
        }
        return true;
    }

    /**
     * Create a backup copy of an NBT compound before reading.
     */
    public static NbtCompound backup(NbtCompound nbt) {
        if (nbt == null) {
            return new NbtCompound();
        }
        return nbt.copy();
    }

    /**
     * Attempt to recover from partial corruption by keeping only keys that can
     * be read without error.
     */
    public static NbtCompound recoverPartial(NbtCompound nbt) {
        if (nbt == null) {
            return new NbtCompound();
        }
        NbtCompound recovered = new NbtCompound();
        for (String key : nbt.getKeys()) {
            try {
                recovered.put(key, nbt.get(key).copy());
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("NbtCorruptionDetector: skipping corrupt key '{}'", key, e);
            }
        }
        return recovered;
    }
}
