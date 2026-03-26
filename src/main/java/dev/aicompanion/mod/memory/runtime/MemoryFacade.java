package dev.aicompanion.mod.memory.runtime;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thin runtime facade over {@link MemorySystem}.
 * <p>
 * All runtime code should use MemoryFacade for structured memory operations
 * (promises, item ledger, spatial POI, skill stats, failure atlas, preferences, events).
 * New ledger data is stored in in-memory maps with NBT persistence hooks.
 */
public final class MemoryFacade {

    private final MemorySystem backend;

    // === Promise Ledger (in-memory, persisted via NBT) ===
    private final List<PromiseEntry> promises = new ArrayList<>();

    // === Item Ledger (in-memory, persisted via NBT) ===
    private final Map<String, Integer> borrowedItems = new HashMap<>();
    private final Map<String, Integer> deliveredItems = new HashMap<>();
    private final List<StoredItemEntry> storedItems = new ArrayList<>();

    // === Skill Stats (in-memory, persisted via NBT) ===
    private final Map<String, SkillStatsEntry> skillStats = new ConcurrentHashMap<>();

    // === Failure Atlas (in-memory, persisted via NBT) ===
    private final List<FailureEntry> failureAtlas = new ArrayList<>();
    private static final int MAX_FAILURE_ENTRIES = 200;

    // === Preference Store (in-memory, persisted via NBT) ===
    private final Map<String, String> preferences = new HashMap<>();

    // ── Records ─────────────────────────────────────────────────────────────

    public record PromiseEntry(String text, long recordedTick, long fulfilledTick, boolean fulfilled) {
        public PromiseEntry asRecorded(long tick) {
            return new PromiseEntry(text, tick, 0L, false);
        }
        public PromiseEntry asFulfilled(long tick) {
            return new PromiseEntry(text, recordedTick, tick, true);
        }
    }

    public record StoredItemEntry(String item, int count, String chestPos, long tick) {}

    public record SkillStatsEntry(int successCount, int failureCount, long totalDurationTicks) {
        public SkillStatsEntry withOutcome(boolean success, int durationTicks) {
            return new SkillStatsEntry(
                successCount + (success ? 1 : 0),
                failureCount + (success ? 0 : 1),
                totalDurationTicks + durationTicks
            );
        }
        public float successRate() {
            int total = successCount + failureCount;
            return total == 0 ? 0f : (float) successCount / total;
        }
        public int avgDuration() {
            int total = successCount + failureCount;
            return total == 0 ? 0 : (int) (totalDurationTicks / total);
        }
    }

    public record FailureEntry(String skill, String reason, BlockPos location, long tick) {}

    public record PoiEntry(String kind, String label, BlockPos pos, long lastSeenTick, int sightings) {}

    // ── Constructor ─────────────────────────────────────────────────────────

    public MemoryFacade(MemorySystem backend) {
        this.backend = backend;
    }

    /** Returns the underlying MemorySystem for direct access when needed. */
    public MemorySystem backend() {
        return backend;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Promise Ledger
    // ═════════════════════════════════════════════════════════════════════════

    public void recordPromise(String promiseText, long tick) {
        if (promiseText == null || promiseText.isBlank()) return;
        promises.add(new PromiseEntry(promiseText, tick, 0L, false));
        backend.record(MemoryEventType.EVALUATION,
            "promise:recorded:" + promiseText, 2, tick, null);
    }

    public void fulfillPromise(String promiseText, long tick) {
        if (promiseText == null || promiseText.isBlank()) return;
        for (int i = 0; i < promises.size(); i++) {
            PromiseEntry entry = promises.get(i);
            if (!entry.fulfilled() && entry.text().equalsIgnoreCase(promiseText)) {
                promises.set(i, entry.asFulfilled(tick));
                backend.record(MemoryEventType.EVALUATION,
                    "promise:fulfilled:" + promiseText, 2, tick, null);
                return;
            }
        }
    }

    public List<String> activePromises() {
        return promises.stream()
            .filter(p -> !p.fulfilled())
            .map(PromiseEntry::text)
            .toList();
    }

    public boolean hasUnfulfilled(String keyword) {
        if (keyword == null || keyword.isBlank()) return false;
        String lower = keyword.toLowerCase(java.util.Locale.ROOT);
        return promises.stream()
            .anyMatch(p -> !p.fulfilled() && p.text().toLowerCase(java.util.Locale.ROOT).contains(lower));
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Item Ledger
    // ═════════════════════════════════════════════════════════════════════════

    public void recordBorrowed(String item, int count, long tick) {
        if (item == null || item.isBlank() || count <= 0) return;
        borrowedItems.merge(item, count, Integer::sum);
        backend.record(MemoryEventType.ACTION_OUTCOME,
            "item:borrowed:" + item + ":" + count, 2, tick, null);
    }

    public void recordDelivered(String item, int count, long tick) {
        if (item == null || item.isBlank() || count <= 0) return;
        deliveredItems.merge(item, count, Integer::sum);
        backend.record(MemoryEventType.ACTION_OUTCOME,
            "item:delivered:" + item + ":" + count, 2, tick, null);
    }

    public void recordStored(String item, int count, String chestPos, long tick) {
        if (item == null || item.isBlank() || count <= 0) return;
        storedItems.add(new StoredItemEntry(item, count, chestPos, tick));
        if (storedItems.size() > 500) {
            storedItems.subList(0, storedItems.size() - 500).clear();
        }
    }

    /** Positive = owe player. Negative = player owes us (unlikely). Zero = even. */
    public int borrowedBalance(String item) {
        if (item == null || item.isBlank()) return 0;
        int borrowed = borrowedItems.getOrDefault(item, 0);
        int delivered = deliveredItems.getOrDefault(item, 0);
        return borrowed - delivered;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Spatial POI (delegates to MemorySystem + PointOfInterestMemory)
    // ═════════════════════════════════════════════════════════════════════════

    public void registerPoi(String kind, String label, BlockPos pos, long tick) {
        if (kind == null || pos == null) return;
        backend.rememberPointOfInterest(kind, label != null ? label : kind, pos, tick);
    }

    public Optional<PoiEntry> findNearest(String kind, BlockPos from, double maxDist) {
        if (kind == null || from == null) return Optional.empty();
        return backend.findNearestPointOfInterest(kind, from, maxDist)
            .map(poi -> new PoiEntry(poi.kind(), poi.label(), poi.position(), poi.lastSeenGameTime(), poi.sightings()));
    }

    public List<PoiEntry> allPoisWithin(BlockPos center, double radius) {
        if (center == null || radius <= 0) return List.of();
        return backend.snapshotPointsOfInterest().stream()
            .filter(poi -> poi.position().isWithinDistance(center, radius))
            .sorted(Comparator.comparingDouble(poi -> poi.position().getSquaredDistance(center)))
            .map(poi -> new PoiEntry(poi.kind(), poi.label(), poi.position(), poi.lastSeenGameTime(), poi.sightings()))
            .toList();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Skill Stats
    // ═════════════════════════════════════════════════════════════════════════

    public void recordSkillOutcome(String skill, boolean success, int durationTicks) {
        if (skill == null || skill.isBlank()) return;
        skillStats.merge(skill,
            new SkillStatsEntry(success ? 1 : 0, success ? 0 : 1, durationTicks),
            (old, inc) -> old.withOutcome(success, durationTicks));
    }

    public float successRate(String skill) {
        if (skill == null) return 0f;
        SkillStatsEntry entry = skillStats.get(skill);
        return entry == null ? 0f : entry.successRate();
    }

    public int avgDuration(String skill) {
        if (skill == null) return 0;
        SkillStatsEntry entry = skillStats.get(skill);
        return entry == null ? 0 : entry.avgDuration();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Failure Atlas
    // ═════════════════════════════════════════════════════════════════════════

    public void recordFailure(String skill, String reason, BlockPos location, long tick) {
        if (skill == null) return;
        failureAtlas.add(new FailureEntry(skill, reason, location, tick));
        if (failureAtlas.size() > MAX_FAILURE_ENTRIES) {
            failureAtlas.subList(0, failureAtlas.size() - MAX_FAILURE_ENTRIES).clear();
        }
        // Also record in backend for long-term persistence
        if (location != null) {
            backend.recordFailure(skill, location, reason != null ? reason : skill);
        }
    }

    public boolean isKnownFailureSpot(String skill, BlockPos location) {
        if (skill == null || location == null) return false;
        return failureAtlas.stream()
            .anyMatch(f -> f.skill().equals(skill) && f.location() != null
                && f.location().isWithinDistance(location, 5.0));
    }

    public List<String> recentFailures(int count) {
        int size = failureAtlas.size();
        int from = Math.max(0, size - count);
        return failureAtlas.subList(from, size).stream()
            .map(f -> f.skill() + ": " + (f.reason() != null ? f.reason() : "unknown"))
            .toList();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Preference Store
    // ═════════════════════════════════════════════════════════════════════════

    public void recordPreference(String key, String value) {
        if (key == null || key.isBlank()) return;
        preferences.put(key, value);
    }

    public Optional<String> getPreference(String key) {
        if (key == null) return Optional.empty();
        return Optional.ofNullable(preferences.get(key));
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Event Log (delegate to MemorySystem)
    // ═════════════════════════════════════════════════════════════════════════

    public void recordEvent(String type, String summary) {
        recordEvent(type, summary, 0L, null);
    }

    public void recordEvent(String type, String summary, long tick, BlockPos pos) {
        if (type == null || summary == null) return;
        MemoryEventType eventType = resolveEventType(type);
        backend.record(eventType, summary, 2, tick, pos);
    }

    public List<String> recentEvents(String type, int count) {
        if (count <= 0) return List.of();
        var events = backend.findRecentEvents(type, count);
        return events.stream()
            .map(e -> e.summary())
            .toList();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // NBT Persistence
    // ═════════════════════════════════════════════════════════════════════════

    private static final String FACADE_KEY = "MemoryFacade";
    private static final String PROMISES_KEY = "Promises";
    private static final String BORROWED_KEY = "BorrowedItems";
    private static final String DELIVERED_KEY = "DeliveredItems";
    private static final String SKILL_STATS_KEY = "SkillStats";
    private static final String FAILURES_KEY = "Failures";
    private static final String PREFS_KEY = "Preferences";

    public void writeNbt(NbtCompound parent) {
        NbtCompound nbt = new NbtCompound();

        // Promises
        NbtList promiseList = new NbtList();
        for (PromiseEntry p : promises) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Text", p.text());
            entry.putLong("RecordedTick", p.recordedTick());
            entry.putLong("FulfilledTick", p.fulfilledTick());
            entry.putBoolean("Fulfilled", p.fulfilled());
            promiseList.add(entry);
        }
        nbt.put(PROMISES_KEY, promiseList);

        // Borrowed items
        NbtCompound borrowed = new NbtCompound();
        borrowedItems.forEach(borrowed::putInt);
        nbt.put(BORROWED_KEY, borrowed);

        // Delivered items
        NbtCompound delivered = new NbtCompound();
        deliveredItems.forEach(delivered::putInt);
        nbt.put(DELIVERED_KEY, delivered);

        // Skill stats
        NbtList statsList = new NbtList();
        skillStats.forEach((skill, stats) -> {
            NbtCompound entry = new NbtCompound();
            entry.putString("Skill", skill);
            entry.putInt("SuccessCount", stats.successCount());
            entry.putInt("FailureCount", stats.failureCount());
            entry.putLong("TotalDuration", stats.totalDurationTicks());
            statsList.add(entry);
        });
        nbt.put(SKILL_STATS_KEY, statsList);

        // Failures (recent subset)
        NbtList failList = new NbtList();
        int failStart = Math.max(0, failureAtlas.size() - 50);
        for (int i = failStart; i < failureAtlas.size(); i++) {
            FailureEntry f = failureAtlas.get(i);
            NbtCompound entry = new NbtCompound();
            entry.putString("Skill", f.skill());
            entry.putString("Reason", f.reason() != null ? f.reason() : "");
            if (f.location() != null) {
                entry.putLong("Pos", f.location().asLong());
            }
            entry.putLong("Tick", f.tick());
            failList.add(entry);
        }
        nbt.put(FAILURES_KEY, failList);

        // Preferences
        NbtCompound prefs = new NbtCompound();
        preferences.forEach(prefs::putString);
        nbt.put(PREFS_KEY, prefs);

        parent.put(FACADE_KEY, nbt);
    }

    public void readNbt(NbtCompound parent) {
        if (!parent.contains(FACADE_KEY, NbtElement.COMPOUND_TYPE)) return;
        NbtCompound nbt = parent.getCompound(FACADE_KEY);

        // Promises
        promises.clear();
        if (nbt.contains(PROMISES_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(PROMISES_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                promises.add(new PromiseEntry(
                    entry.getString("Text"),
                    entry.getLong("RecordedTick"),
                    entry.getLong("FulfilledTick"),
                    entry.getBoolean("Fulfilled")
                ));
            }
        }

        // Borrowed items
        borrowedItems.clear();
        if (nbt.contains(BORROWED_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound borrowed = nbt.getCompound(BORROWED_KEY);
            for (String key : borrowed.getKeys()) {
                borrowedItems.put(key, borrowed.getInt(key));
            }
        }

        // Delivered items
        deliveredItems.clear();
        if (nbt.contains(DELIVERED_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound delivered = nbt.getCompound(DELIVERED_KEY);
            for (String key : delivered.getKeys()) {
                deliveredItems.put(key, delivered.getInt(key));
            }
        }

        // Skill stats
        skillStats.clear();
        if (nbt.contains(SKILL_STATS_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(SKILL_STATS_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                skillStats.put(entry.getString("Skill"), new SkillStatsEntry(
                    entry.getInt("SuccessCount"),
                    entry.getInt("FailureCount"),
                    entry.getLong("TotalDuration")
                ));
            }
        }

        // Failures
        failureAtlas.clear();
        if (nbt.contains(FAILURES_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(FAILURES_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                BlockPos pos = entry.contains("Pos") ? BlockPos.fromLong(entry.getLong("Pos")) : null;
                failureAtlas.add(new FailureEntry(
                    entry.getString("Skill"),
                    entry.getString("Reason"),
                    pos,
                    entry.getLong("Tick")
                ));
            }
        }

        // Preferences
        preferences.clear();
        if (nbt.contains(PREFS_KEY, NbtElement.COMPOUND_TYPE)) {
            NbtCompound prefs = nbt.getCompound(PREFS_KEY);
            for (String key : prefs.getKeys()) {
                preferences.put(key, prefs.getString(key));
            }
        }
    }

    // ── Internal helpers ────────────────────────────────────────────────────

    private static MemoryEventType resolveEventType(String type) {
        if (type == null) return MemoryEventType.OBSERVATION;
        return switch (type.toLowerCase(java.util.Locale.ROOT)) {
            case "command" -> MemoryEventType.COMMAND;
            case "hazard" -> MemoryEventType.HAZARD;
            case "action_outcome" -> MemoryEventType.ACTION_OUTCOME;
            case "evaluation" -> MemoryEventType.EVALUATION;
            case "point_of_interest", "poi" -> MemoryEventType.POINT_OF_INTEREST;
            case "player_action" -> MemoryEventType.PLAYER_ACTION;
            case "reflection" -> MemoryEventType.REFLECTION;
            default -> MemoryEventType.OBSERVATION;
        };
    }
}
