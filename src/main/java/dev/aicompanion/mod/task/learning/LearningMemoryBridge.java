package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.memory.ActionOutcomeStats;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class LearningMemoryBridge {
    static final String MEMORY_PREFIX = "learning:";
    static final int MEMORY_SEARCH_LIMIT = 10;
    static final double PROMOTION_THRESHOLD = 0.8D;
    private static final String ACTION_OUTCOMES_KEY = "ActionOutcomes";
    private static final String ACTION_KEY_KEY = "ActionKey";
    private static final String EXPERIENCE_PREFIX = MEMORY_PREFIX + "experience:";
    private static final String DEATH_PREFIX = MEMORY_PREFIX + "death:";
    private static final String PROMOTED_PREFIX = MEMORY_PREFIX + "promoted:";

    public void saveToMemory(MemorySystem memory, TaskSuccessTracker tracker) {
        if (memory == null || tracker == null) {
            return;
        }
        for (Map.Entry<String, int[]> entry : tracker.snapshotCounts().entrySet()) {
            for (int i = 0; i < entry.getValue()[0]; i++) {
                memory.recordActionOutcome(MEMORY_PREFIX + entry.getKey(), true, 0L, null, "learning:" + entry.getKey() + ":success");
            }
            for (int i = 0; i < entry.getValue()[1]; i++) {
                memory.recordActionOutcome(MEMORY_PREFIX + entry.getKey(), false, 0L, null, "learning:" + entry.getKey() + ":failure");
            }
        }
    }

    public void loadFromMemory(MemorySystem memory, TaskSuccessTracker tracker) {
        if (memory == null || tracker == null) {
            return;
        }
        NbtCompound nbt = new NbtCompound();
        memory.writeNbt(nbt);
        NbtList list = nbt.getList(ACTION_OUTCOMES_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound outcomeNbt = list.getCompound(i);
            String key = outcomeNbt.getString(ACTION_KEY_KEY);
            if (!key.startsWith(MEMORY_PREFIX)) {
                continue;
            }
            ActionOutcomeStats stats = ActionOutcomeStats.fromNbt(outcomeNbt);
            tracker.restore(key.substring(MEMORY_PREFIX.length()), stats.successCount(), stats.failureCount());
        }
    }

    public void saveToMemory(MemorySystem memory, LearningEngine engine, long gameTime) {
        if (memory == null || engine == null) {
            return;
        }
        saveToMemory(memory, engine.successTracker());
        for (LearningEngine.ExperienceRecord record : engine.experienceRecordsSnapshot().stream().limit(MEMORY_SEARCH_LIMIT).toList()) {
            memory.record(
                MemoryEventType.REFLECTION,
                EXPERIENCE_PREFIX
                    + "action=" + record.actionId()
                    + ":domain=" + record.domain()
                    + ":success=" + record.success()
                    + ":detail=" + record.detail(),
                record.permanent() ? 4 : 2,
                Math.max(record.gameTick(), gameTime),
                null
            );
        }
        for (LearningEngine.DeathRecord record : engine.deathRecordsSnapshot().stream().limit(MEMORY_SEARCH_LIMIT).toList()) {
            memory.record(
                MemoryEventType.HAZARD,
                DEATH_PREFIX
                    + "cause=" + record.causeKey()
                    + ":action=" + record.previousAction()
                    + ":equipment=" + record.equipmentState(),
                5,
                Math.max(record.gameTick(), gameTime),
                record.pos()
            );
        }
    }

    public void loadFromMemory(MemorySystem memory, LearningEngine engine) {
        if (memory == null || engine == null) {
            return;
        }
        loadFromMemory(memory, engine.successTracker());
        for (MemoryEvent event : memory.snapshot()) {
            String summary = normalize(event.summary());
            if (summary.startsWith(EXPERIENCE_PREFIX)) {
                String action = extract(summary, "action=");
                boolean success = Boolean.parseBoolean(extract(summary, "success="));
                if (!action.isBlank()) {
                    engine.recordTaskResult(action, success);
                }
            } else if (summary.startsWith(DEATH_PREFIX)) {
                String cause = extract(summary, "cause=");
                String previousAction = extract(summary, "action=");
                engine.recordDeathExperience(cause, event.position(), extract(summary, "equipment="), previousAction, 20, event.gameTime());
            }
        }
    }

    public List<String> recallRelevant(MemorySystem memory, String context, int limit) {
        if (memory == null) {
            return List.of();
        }
        String normalizedContext = normalize(context);
        int max = limit <= 0 ? MEMORY_SEARCH_LIMIT : Math.min(MEMORY_SEARCH_LIMIT, limit);
        List<String> results = new ArrayList<>();
        for (MemoryEvent event : memory.snapshot().stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .toList()) {
            String summary = normalize(event.summary());
            if (!summary.startsWith(MEMORY_PREFIX)) {
                continue;
            }
            if (!normalizedContext.isBlank() && !summary.contains(normalizedContext)) {
                continue;
            }
            results.add(event.summary());
            if (results.size() >= max) {
                break;
            }
        }
        return List.copyOf(results);
    }

    public int promoteImportantExperiences(MemorySystem memory, LearningEngine engine, long gameTime) {
        if (memory == null || engine == null) {
            return 0;
        }
        int promoted = 0;
        for (LearningEngine.ExperienceRecord record : engine.experienceRecordsSnapshot()) {
            if (record.weight() < PROMOTION_THRESHOLD) {
                continue;
            }
            memory.record(
                MemoryEventType.EVALUATION,
                PROMOTED_PREFIX + "action=" + record.actionId() + ":domain=" + record.domain() + ":detail=" + record.detail(),
                3,
                Math.max(record.gameTick(), gameTime),
                null
            );
            promoted++;
            if (promoted >= MEMORY_SEARCH_LIMIT) {
                break;
            }
        }
        return promoted;
    }

    private static String extract(String summary, String key) {
        int start = summary.indexOf(key);
        if (start < 0) {
            return "";
        }
        int end = summary.indexOf(':', start + key.length());
        if (end < 0) {
            end = summary.length();
        }
        return summary.substring(start + key.length(), end);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
