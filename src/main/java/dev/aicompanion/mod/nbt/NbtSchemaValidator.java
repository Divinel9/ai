package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates an NBT compound against an expected schema definition.
 * Can check required keys, value types, and auto-repair missing fields with defaults.
 */
public final class NbtSchemaValidator {

    /**
     * A single field expectation in the schema.
     */
    public record FieldSpec(String key, byte expectedType, boolean required, NbtElement defaultValue) {}

    private final Map<String, FieldSpec> fields = new LinkedHashMap<>();

    public NbtSchemaValidator require(String key, byte nbtType) {
        this.fields.put(key, new FieldSpec(key, nbtType, true, null));
        return this;
    }

    public NbtSchemaValidator optional(String key, byte nbtType) {
        this.fields.put(key, new FieldSpec(key, nbtType, false, null));
        return this;
    }

    public NbtSchemaValidator requireWithDefault(String key, byte nbtType, NbtElement defaultValue) {
        this.fields.put(key, new FieldSpec(key, nbtType, true, defaultValue));
        return this;
    }

    /**
     * Validate the compound. Returns a list of issues found (empty = valid).
     */
    public List<String> validate(NbtCompound nbt) {
        List<String> issues = new ArrayList<>();
        if (nbt == null) {
            issues.add("NbtCompound is null");
            return issues;
        }
        for (FieldSpec spec : this.fields.values()) {
            if (!nbt.contains(spec.key())) {
                if (spec.required()) {
                    issues.add("Missing required key: " + spec.key());
                }
            } else {
                byte actualType = nbt.get(spec.key()).getType();
                if (actualType != spec.expectedType()) {
                    issues.add("Wrong type for key '" + spec.key() + "': expected "
                        + spec.expectedType() + " but got " + actualType);
                }
            }
        }
        return issues;
    }

    /**
     * Validate and auto-repair missing required fields with their defaults.
     * Returns list of repaired keys.
     */
    public List<String> validateAndRepair(NbtCompound nbt) {
        List<String> repaired = new ArrayList<>();
        if (nbt == null) {
            return repaired;
        }
        for (FieldSpec spec : this.fields.values()) {
            if (!nbt.contains(spec.key()) && spec.required() && spec.defaultValue() != null) {
                nbt.put(spec.key(), spec.defaultValue().copy());
                repaired.add(spec.key());
                AiCompanionMod.LOGGER.info("NbtSchemaValidator: auto-repaired missing key '{}'", spec.key());
            }
        }
        return repaired;
    }
}
