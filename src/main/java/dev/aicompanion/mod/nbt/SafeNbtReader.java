package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.util.UUID;

/**
 * Safe NBT reading utilities with fallback defaults.
 * Prevents crashes from missing keys, wrong types, or corrupted data.
 */
public final class SafeNbtReader {

    private SafeNbtReader() {}

    public static String getStringOrDefault(NbtCompound nbt, String key, String defaultValue) {
        if (nbt == null || !nbt.contains(key)) {
            return defaultValue;
        }
        try {
            return nbt.getString(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read string '{}', using default", key, e);
            return defaultValue;
        }
    }

    public static int getIntOrDefault(NbtCompound nbt, String key, int defaultValue) {
        if (nbt == null || !nbt.contains(key)) {
            return defaultValue;
        }
        try {
            return nbt.getInt(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read int '{}', using default", key, e);
            return defaultValue;
        }
    }

    public static long getLongOrDefault(NbtCompound nbt, String key, long defaultValue) {
        if (nbt == null || !nbt.contains(key)) {
            return defaultValue;
        }
        try {
            return nbt.getLong(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read long '{}', using default", key, e);
            return defaultValue;
        }
    }

    public static double getDoubleOrDefault(NbtCompound nbt, String key, double defaultValue) {
        if (nbt == null || !nbt.contains(key)) {
            return defaultValue;
        }
        try {
            return nbt.getDouble(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read double '{}', using default", key, e);
            return defaultValue;
        }
    }

    public static boolean getBoolOrDefault(NbtCompound nbt, String key, boolean defaultValue) {
        if (nbt == null || !nbt.contains(key)) {
            return defaultValue;
        }
        try {
            return nbt.getBoolean(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read boolean '{}', using default", key, e);
            return defaultValue;
        }
    }

    /**
     * Safe enum parsing with fallback. Returns the fallback if the key is missing,
     * empty, or contains an invalid enum constant name.
     */
    public static <E extends Enum<E>> E getEnumOrDefault(NbtCompound nbt, String key, Class<E> enumClass, E fallback) {
        if (nbt == null || !nbt.contains(key)) {
            return fallback;
        }
        try {
            String name = nbt.getString(key);
            if (name == null || name.isEmpty()) {
                return fallback;
            }
            return Enum.valueOf(enumClass, name);
        } catch (IllegalArgumentException e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: invalid enum value for '{}' in {}, using fallback {}",
                key, enumClass.getSimpleName(), fallback, e);
            return fallback;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read enum '{}', using fallback", key, e);
            return fallback;
        }
    }

    /**
     * Safe UUID parsing with fallback. Returns the fallback if the key is missing
     * or the stored value is not a valid UUID.
     */
    public static UUID getUuidOrDefault(NbtCompound nbt, String key, UUID fallback) {
        if (nbt == null || !nbt.containsUuid(key)) {
            return fallback;
        }
        try {
            return nbt.getUuid(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read UUID '{}', using fallback", key, e);
            return fallback;
        }
    }

    /**
     * Safe compound reading. Returns an empty compound if the key is missing or corrupt.
     */
    public static NbtCompound getCompoundOrEmpty(NbtCompound nbt, String key) {
        if (nbt == null || !nbt.contains(key)) {
            return new NbtCompound();
        }
        try {
            return nbt.getCompound(key);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafeNbtReader: failed to read compound '{}', returning empty", key, e);
            return new NbtCompound();
        }
    }

    /**
     * Validate that a compound contains all required keys.
     */
    public static boolean hasAllKeys(NbtCompound nbt, String... keys) {
        if (nbt == null) return false;
        for (String key : keys) {
            if (!nbt.contains(key)) return false;
        }
        return true;
    }
}
