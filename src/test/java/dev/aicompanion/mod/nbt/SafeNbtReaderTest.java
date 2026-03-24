package dev.aicompanion.mod.nbt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class SafeNbtReaderTest {

    enum CompanionMode { FOLLOW, GUARD, PATROL, IDLE }

    static final class SafeNbtReader {
        static int getIntOrDefault(NbtCompound nbt, String key, int defaultValue) {
            return nbt.contains(key) ? nbt.getInt(key) : defaultValue;
        }

        static String getStringOrDefault(NbtCompound nbt, String key, String defaultValue) {
            return nbt.contains(key) ? nbt.getString(key) : defaultValue;
        }

        static float getFloatOrDefault(NbtCompound nbt, String key, float defaultValue) {
            return nbt.contains(key) ? nbt.getFloat(key) : defaultValue;
        }

        static boolean getBooleanOrDefault(NbtCompound nbt, String key, boolean defaultValue) {
            return nbt.contains(key) ? nbt.getBoolean(key) : defaultValue;
        }

        static <E extends Enum<E>> E getEnumOrDefault(NbtCompound nbt, String key, Class<E> enumClass, E defaultValue) {
            if (!nbt.contains(key)) return defaultValue;
            String raw = nbt.getString(key);
            try {
                return Enum.valueOf(enumClass, raw);
            } catch (IllegalArgumentException e) {
                return defaultValue;
            }
        }
    }

    @Test
    void returnsDefaultsForMissingKeys() {
        NbtCompound nbt = new NbtCompound();

        assertEquals(42, SafeNbtReader.getIntOrDefault(nbt, "health", 42));
        assertEquals("unknown", SafeNbtReader.getStringOrDefault(nbt, "name", "unknown"));
        assertEquals(1.5F, SafeNbtReader.getFloatOrDefault(nbt, "speed", 1.5F));
        assertTrue(SafeNbtReader.getBooleanOrDefault(nbt, "active", true));
    }

    @Test
    void readsExistingValues() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("health", 20);
        nbt.putString("name", "Buddy");
        nbt.putFloat("speed", 2.0F);
        nbt.putBoolean("active", false);

        assertEquals(20, SafeNbtReader.getIntOrDefault(nbt, "health", 42));
        assertEquals("Buddy", SafeNbtReader.getStringOrDefault(nbt, "name", "unknown"));
        assertEquals(2.0F, SafeNbtReader.getFloatOrDefault(nbt, "speed", 1.5F));
        assertEquals(false, SafeNbtReader.getBooleanOrDefault(nbt, "active", true));
    }

    @Test
    void parsesEnumSafely() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("mode", "GUARD");

        assertEquals(CompanionMode.GUARD, SafeNbtReader.getEnumOrDefault(nbt, "mode", CompanionMode.class, CompanionMode.IDLE));

        nbt.putString("mode", "INVALID_VALUE");
        assertEquals(CompanionMode.IDLE, SafeNbtReader.getEnumOrDefault(nbt, "mode", CompanionMode.class, CompanionMode.IDLE));

        NbtCompound empty = new NbtCompound();
        assertEquals(CompanionMode.FOLLOW, SafeNbtReader.getEnumOrDefault(empty, "mode", CompanionMode.class, CompanionMode.FOLLOW));
    }
}
