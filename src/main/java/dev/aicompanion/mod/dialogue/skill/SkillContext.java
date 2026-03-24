package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public record SkillContext(
    CompanionEntity companion,
    ServerPlayerEntity owner,
    Entity targetEntity,
    BlockPos targetPos,
    List<String> requiredItems,
    Map<String, Object> parameters,
    long tick
) {
    public SkillContext {
        requiredItems = requiredItems == null ? List.of() : List.copyOf(requiredItems);
        parameters = parameters == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(parameters));
        tick = Math.max(0L, tick);
    }

    public static SkillContext empty() {
        return new SkillContext(null, null, null, null, List.of(), Map.of(), 0L);
    }

    public static SkillContext empty(CompanionEntity companion) {
        return new SkillContext(
            companion,
            companion == null ? null : companion.getOwnerPlayer(),
            null,
            companion == null ? null : companion.getBlockPos(),
            List.of(),
            Map.of(),
            companion == null || companion.getWorld() == null ? 0L : companion.getWorld().getTime()
        );
    }

    public String parameter(String key) {
        Object value = this.parameters.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    public String stringParam(String key, String fallback) {
        String value = parameter(key);
        return value.isBlank() ? (fallback == null ? "" : fallback) : value;
    }

    public int intParam(String key, int fallback) {
        Object value = this.parameters.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public double doubleParam(String key, double fallback) {
        Object value = this.parameters.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public boolean boolParam(String key, boolean fallback) {
        Object value = this.parameters.get(key);
        if (value instanceof Boolean flag) {
            return flag;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return fallback;
    }
}
