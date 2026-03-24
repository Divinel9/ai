package dev.aicompanion.mod.task.skill;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class SkillNbtSerializer {
    private static final String NAME_KEY = "Name";
    private static final String DESCRIPTION_KEY = "Description";
    private static final String CODE_KEY = "Code";
    private static final String PARAMETERS_KEY = "Parameters";
    private static final String SUCCESS_RATE_KEY = "SuccessRate";
    private static final String VERSION_KEY = "Version";
    private static final String CREATED_AT_KEY = "CreatedAt";
    private static final String LAST_USED_AT_KEY = "LastUsedAt";
    private static final String CATEGORY_KEY = "Category";
    private static final String TAGS_KEY = "Tags";
    private static final String DEPENDENCIES_KEY = "Dependencies";
    private static final String SKILLS_KEY = "Skills";
    private static final String HISTORY_KEY = "VersionHistory";
    private static final String HISTORY_NAME_KEY = "SkillName";
    private static final String HISTORY_ENTRIES_KEY = "Entries";
    private static final String COMPOSITE_TYPE_KEY = "CompositeType";
    private static final String COMPOSITE_STEPS_KEY = "CompositeSteps";
    private static final String COMPOSITE_SHARED_PARAMS_KEY = "CompositeParams";
    private static final String COMPOSITE_CONDITION_KEY = "CompositeCondition";
    private static final String COMPOSITE_THEN_KEY = "CompositeThen";
    private static final String COMPOSITE_ELSE_KEY = "CompositeElse";
    private static final String COMPOSITE_BODY_KEY = "CompositeBody";
    private static final String COMPOSITE_MAX_ITER_KEY = "CompositeMaxIter";
    private static final String COMPOSITE_FALLBACK_KEY = "CompositeFallback";

    public NbtCompound serialize(SkillRecord skill) {
        NbtCompound root = new NbtCompound();
        if (skill == null) {
            return root;
        }
        root.putString(NAME_KEY, skill.name());
        root.putString(DESCRIPTION_KEY, skill.description());
        root.putString(CODE_KEY, skill.code());
        root.put(PARAMETERS_KEY, serializeMap(skill.parameters()));
        root.putDouble(SUCCESS_RATE_KEY, skill.successRate());
        root.putInt(VERSION_KEY, skill.version());
        root.putLong(CREATED_AT_KEY, skill.createdAt());
        root.putLong(LAST_USED_AT_KEY, skill.lastUsedAt());
        root.putString(CATEGORY_KEY, skill.category().name());
        root.put(TAGS_KEY, serializeStrings(skill.tags()));
        root.put(DEPENDENCIES_KEY, serializeStrings(skill.dependencies()));
        return root;
    }

    public SkillRecord deserialize(NbtCompound nbt) {
        if (nbt == null) {
            return null;
        }
        SkillRegistry.SkillCategory category;
        try {
            category = SkillRegistry.SkillCategory.valueOf(nbt.getString(CATEGORY_KEY).toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            category = SkillRegistry.SkillCategory.UTILITY;
        }
        return new SkillRecord(
            nbt.getString(NAME_KEY),
            nbt.getString(DESCRIPTION_KEY),
            nbt.getString(CODE_KEY),
            deserializeMap(nbt.getCompound(PARAMETERS_KEY)),
            nbt.contains(SUCCESS_RATE_KEY, NbtElement.DOUBLE_TYPE) ? nbt.getDouble(SUCCESS_RATE_KEY) : 0.5D,
            nbt.contains(VERSION_KEY, NbtElement.INT_TYPE) ? nbt.getInt(VERSION_KEY) : 1,
            nbt.contains(CREATED_AT_KEY, NbtElement.LONG_TYPE) ? nbt.getLong(CREATED_AT_KEY) : 0L,
            nbt.contains(LAST_USED_AT_KEY, NbtElement.LONG_TYPE) ? nbt.getLong(LAST_USED_AT_KEY) : 0L,
            category,
            new LinkedHashSet<>(deserializeStrings(nbt.getList(TAGS_KEY, NbtElement.STRING_TYPE))),
            deserializeStrings(nbt.getList(DEPENDENCIES_KEY, NbtElement.STRING_TYPE))
        );
    }

    public NbtCompound serializeRegistry(SkillRegistry registry) {
        NbtCompound root = new NbtCompound();
        if (registry == null) {
            return root;
        }
        NbtList skills = new NbtList();
        for (SkillRecord skill : registry.allSkills()) {
            skills.add(serialize(skill));
        }
        root.put(SKILLS_KEY, skills);
        NbtList history = new NbtList();
        registry.versionHistorySnapshot().forEach((name, entries) -> {
            NbtCompound historyEntry = new NbtCompound();
            historyEntry.putString(HISTORY_NAME_KEY, name);
            NbtList serializedEntries = new NbtList();
            for (SkillRecord record : entries) {
                serializedEntries.add(serialize(record));
            }
            historyEntry.put(HISTORY_ENTRIES_KEY, serializedEntries);
            history.add(historyEntry);
        });
        root.put(HISTORY_KEY, history);
        return root;
    }

    public SkillRegistry deserializeRegistry(NbtCompound nbt) {
        SkillRegistry registry = new SkillRegistry();
        if (nbt == null) {
            return registry;
        }
        NbtList skills = nbt.contains(SKILLS_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(SKILLS_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int index = 0; index < skills.size(); index++) {
            SkillRecord skill = deserialize(skills.getCompound(index));
            if (skill == null || skill.name().isBlank()) {
                AiCompanionMod.LOGGER.warn("skill.serializer:skip_corrupt_skill:index={}", index);
                continue;
            }
            registry.register(skill);
        }
        NbtList history = nbt.contains(HISTORY_KEY, NbtElement.LIST_TYPE)
            ? nbt.getList(HISTORY_KEY, NbtElement.COMPOUND_TYPE)
            : new NbtList();
        for (int index = 0; index < history.size(); index++) {
            NbtCompound historyNbt = history.getCompound(index);
            String name = historyNbt.getString(HISTORY_NAME_KEY);
            if (name.isBlank()) {
                continue;
            }
            NbtList entries = historyNbt.contains(HISTORY_ENTRIES_KEY, NbtElement.LIST_TYPE)
                ? historyNbt.getList(HISTORY_ENTRIES_KEY, NbtElement.COMPOUND_TYPE)
                : new NbtList();
            List<SkillRecord> records = new ArrayList<>();
            for (int recordIndex = 0; recordIndex < entries.size(); recordIndex++) {
                SkillRecord record = deserialize(entries.getCompound(recordIndex));
                if (record != null && !record.name().isBlank()) {
                    records.add(record);
                }
            }
            registry.replaceHistory(name, records);
        }
        return registry;
    }

    public NbtCompound serializeCompositeSkill(SkillComposer.CompositeSkill composite) {
        NbtCompound root = new NbtCompound();
        if (composite == null) {
            return root;
        }
        root.putString(NAME_KEY, composite.name());
        root.putString(COMPOSITE_TYPE_KEY, composite.type().name());
        root.put(COMPOSITE_STEPS_KEY, serializeStrings(composite.steps()));
        root.put(COMPOSITE_SHARED_PARAMS_KEY, serializeMap(composite.sharedParams()));
        root.putString(COMPOSITE_CONDITION_KEY, composite.conditionSkill());
        root.putString(COMPOSITE_THEN_KEY, composite.thenSkill());
        root.putString(COMPOSITE_ELSE_KEY, composite.elseSkill());
        root.putString(COMPOSITE_BODY_KEY, composite.bodySkill());
        root.putInt(COMPOSITE_MAX_ITER_KEY, composite.maxIterations());
        root.putString(COMPOSITE_FALLBACK_KEY, composite.fallbackSkill());
        return root;
    }

    public SkillComposer.CompositeSkill deserializeCompositeSkill(NbtCompound nbt) {
        if (nbt == null) {
            return null;
        }
        SkillComposer.CompositionType type;
        try {
            type = SkillComposer.CompositionType.valueOf(nbt.getString(COMPOSITE_TYPE_KEY).toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            type = SkillComposer.CompositionType.SEQUENTIAL;
        }
        return new SkillComposer.CompositeSkill(
            nbt.getString(NAME_KEY),
            type,
            deserializeStrings(nbt.getList(COMPOSITE_STEPS_KEY, NbtElement.STRING_TYPE)),
            deserializeMap(nbt.getCompound(COMPOSITE_SHARED_PARAMS_KEY)),
            nbt.getString(COMPOSITE_CONDITION_KEY),
            nbt.getString(COMPOSITE_THEN_KEY),
            nbt.getString(COMPOSITE_ELSE_KEY),
            nbt.getString(COMPOSITE_BODY_KEY),
            nbt.contains(COMPOSITE_MAX_ITER_KEY, NbtElement.INT_TYPE) ? nbt.getInt(COMPOSITE_MAX_ITER_KEY) : SkillComposer.DEFAULT_MAX_ITERATIONS,
            nbt.getString(COMPOSITE_FALLBACK_KEY)
        );
    }

    private static NbtCompound serializeMap(Map<String, String> map) {
        NbtCompound root = new NbtCompound();
        if (map == null) {
            return root;
        }
        map.forEach(root::putString);
        return root;
    }

    private static Map<String, String> deserializeMap(NbtCompound nbt) {
        if (nbt == null) {
            return Map.of();
        }
        LinkedHashMap<String, String> values = new LinkedHashMap<>();
        for (String key : nbt.getKeys()) {
            values.put(key, nbt.getString(key));
        }
        return Map.copyOf(values);
    }

    private static NbtList serializeStrings(Iterable<String> values) {
        NbtList list = new NbtList();
        if (values == null) {
            return list;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                list.add(NbtString.of(value));
            }
        }
        return list;
    }

    private static List<String> deserializeStrings(NbtList list) {
        if (list == null) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            values.add(list.getString(index));
        }
        return List.copyOf(values);
    }
}
