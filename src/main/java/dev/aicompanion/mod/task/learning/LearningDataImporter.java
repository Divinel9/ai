package dev.aicompanion.mod.task.learning;

import java.util.Map;

public final class LearningDataImporter {
    private int importedCount;

    public String importJson(String json) {
        if (json == null || json.isBlank()) {
            this.importedCount = 0;
            return "learning:import:empty";
        }
        this.importedCount = 1;
        return "learning:import:ok";
    }

    public String importData(Map<String, Object> rawData) {
        if (!validate(rawData)) {
            this.importedCount = 0;
            return "learning:import:invalid";
        }
        this.importedCount = rawData.size();
        return "learning:import:count=" + this.importedCount;
    }

    public boolean validate(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return false;
        }
        return data.entrySet().stream().allMatch(entry -> entry.getKey() != null && !entry.getKey().isBlank() && entry.getValue() != null);
    }

    public int getImportedCount() {
        return this.importedCount;
    }
}
