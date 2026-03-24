package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class FarmingFieldNamer {
    static final int FIELD_NAME_MAX_LENGTH = 32;

    private final Map<String, String> namesByFieldId = new HashMap<>();
    private final Map<String, String> fieldIdsByName = new HashMap<>();

    void assignName(String fieldId, String name) {
        if (fieldId == null || fieldId.isBlank() || name == null || name.isBlank()) {
            return;
        }
        String normalizedFieldId = fieldId.toLowerCase(java.util.Locale.ROOT);
        String normalizedName = name.trim();
        if (normalizedName.length() > FIELD_NAME_MAX_LENGTH) {
            normalizedName = normalizedName.substring(0, FIELD_NAME_MAX_LENGTH);
        }
        namesByFieldId.put(normalizedFieldId, normalizedName);
        fieldIdsByName.put(normalizedName.toLowerCase(java.util.Locale.ROOT), normalizedFieldId);
    }

    Optional<String> getNamedField(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(fieldIdsByName.get(name.toLowerCase(java.util.Locale.ROOT)));
    }

    String emitCode(String fieldId) {
        String normalized = fieldId == null || fieldId.isBlank() ? "field" : fieldId.toLowerCase(java.util.Locale.ROOT);
        return "farm:field_name:field=" + normalized;
    }
}
