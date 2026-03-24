package dev.aicompanion.mod.nbt;

import net.minecraft.nbt.NbtCompound;

import java.util.UUID;

/**
 * Fluent builder for constructing NbtCompound instances.
 */
public final class NbtCompoundBuilder {
    private final NbtCompound compound = new NbtCompound();

    public NbtCompoundBuilder putString(String key, String value) {
        if (key != null && value != null) {
            this.compound.putString(key, value);
        }
        return this;
    }

    public NbtCompoundBuilder putInt(String key, int value) {
        if (key != null) {
            this.compound.putInt(key, value);
        }
        return this;
    }

    public NbtCompoundBuilder putLong(String key, long value) {
        if (key != null) {
            this.compound.putLong(key, value);
        }
        return this;
    }

    public NbtCompoundBuilder putDouble(String key, double value) {
        if (key != null) {
            this.compound.putDouble(key, value);
        }
        return this;
    }

    public NbtCompoundBuilder putBoolean(String key, boolean value) {
        if (key != null) {
            this.compound.putBoolean(key, value);
        }
        return this;
    }

    public NbtCompoundBuilder putFloat(String key, float value) {
        if (key != null) {
            this.compound.putFloat(key, value);
        }
        return this;
    }

    public <E extends Enum<E>> NbtCompoundBuilder putEnum(String key, E enumValue) {
        if (key != null && enumValue != null) {
            this.compound.putString(key, enumValue.name());
        }
        return this;
    }

    public NbtCompoundBuilder putUuid(String key, UUID uuid) {
        if (key != null && uuid != null) {
            this.compound.putUuid(key, uuid);
        }
        return this;
    }

    public NbtCompoundBuilder putCompound(String key, NbtCompound child) {
        if (key != null && child != null) {
            this.compound.put(key, child);
        }
        return this;
    }

    /**
     * Build and return the constructed NbtCompound.
     */
    public NbtCompound build() {
        return this.compound;
    }
}
