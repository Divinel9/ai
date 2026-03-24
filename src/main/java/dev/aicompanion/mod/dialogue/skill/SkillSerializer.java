package dev.aicompanion.mod.dialogue.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class SkillSerializer {
    public static final String TYPE_PERSISTED = "persisted";

    public NbtCompound serialize(Skill skill, SkillStats stats) {
        NbtCompound nbt = new NbtCompound();
        if (skill == null) {
            return nbt;
        }
        nbt.putString("Name", skill.getName());
        nbt.putString("Description", skill.getDescription());
        nbt.putString("Category", skill.getCategory().name());
        nbt.putInt("Version", skill.getVersion());
        nbt.putString("Type", TYPE_PERSISTED);
        if (stats != null) {
            nbt.putInt("TotalExecutions", stats.totalExecutions());
            nbt.putInt("SuccessCount", stats.successCount());
            nbt.putInt("FailCount", stats.failCount());
            nbt.putLong("AvgExecutionTimeMs", stats.avgExecutionTimeMs());
            nbt.putLong("LastExecuted", stats.lastExecuted());
        }
        return nbt;
    }

    public JsonObject toJson(Skill skill, SkillStats stats, String sourceCode) {
        JsonObject json = new JsonObject();
        if (skill == null) {
            return json;
        }
        json.addProperty("name", skill.getName());
        json.addProperty("description", skill.getDescription());
        json.addProperty("category", skill.getCategory().name());
        json.addProperty("version", skill.getVersion());
        json.addProperty("successRate", stats == null ? 0.0D : stats.successRate());
        json.addProperty("source", sourceCode == null ? "" : sourceCode);
        return json;
    }

    public Skill deserialize(NbtCompound nbt) {
        if (nbt == null || !nbt.contains("Name")) {
            return null;
        }
        return new PersistedSkill(
            nbt.getString("Name"),
            nbt.getString("Description"),
            safeCategory(nbt.getString("Category")),
            Math.max(1, nbt.getInt("Version"))
        );
    }

    public Skill fromJson(JsonObject json) {
        if (json == null || !json.has("name")) {
            return null;
        }
        return new PersistedSkill(
            json.get("name").getAsString(),
            json.has("description") ? json.get("description").getAsString() : "",
            safeCategory(json.has("category") ? json.get("category").getAsString() : ""),
            json.has("version") ? Math.max(1, json.get("version").getAsInt()) : 1
        );
    }

    private static SkillCategory safeCategory(String raw) {
        try {
            return SkillCategory.valueOf(raw == null ? "" : raw);
        } catch (IllegalArgumentException ignored) {
            return SkillCategory.UTILITY;
        }
    }

    private static final class PersistedSkill extends AbstractSkill {
        private PersistedSkill(String name, String description, SkillCategory category, int version) {
            super(name, description, category, version);
        }

        @Override
        protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
            long startedAt = startedAt();
            if (companion != null && companion.getBehaviorSettings() != null) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("skill:persisted:" + getName());
            }
            return companion != null
                ? success("skill:persisted:execute", startedAt, Map.of("skill", getName()))
                : failure("skill:persisted:missing_companion", startedAt, "missing_companion");
        }
    }
}
