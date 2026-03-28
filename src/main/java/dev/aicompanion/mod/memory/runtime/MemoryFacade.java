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

    // === Route Heatmap (in-memory, persisted via NBT) ===
    private final List<RouteRecord> routeRecords = new ArrayList<>();
    private static final int MAX_ROUTE_RECORDS = 300;

    // === Preference Confidence (in-memory, persisted via NBT) ===
    private final Map<String, PreferenceConfidence> preferenceConfidence = new HashMap<>();

    // === Reflection Summaries (in-memory, persisted via NBT) ===
    private final List<ReflectionEntry> reflections = new ArrayList<>();
    private static final int MAX_REFLECTIONS = 20;

    // === POI Confidence (in-memory, persisted via NBT) ===
    private final Map<String, MemoryConfidence> poiConfidence = new HashMap<>();
    private static final long POI_DECAY_INTERVAL_TICKS = 6000L;

    // === Failure Confidence (in-memory, persisted via NBT) ===
    private final Map<String, FailureConfidence> failureConfidenceMap = new HashMap<>();

    // === Unfinished Tasks (in-memory, persisted via NBT) ===
    private final List<UnfinishedTask> unfinishedTasks = new ArrayList<>();
    private static final int MAX_UNFINISHED_TASKS = 10;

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

    public record RouteRecord(BlockPos from, BlockPos to, boolean success, String reason, long tick) {}

    public record PreferenceConfidence(int approvals, int corrections) {
        public PreferenceConfidence withApproval() {
            return new PreferenceConfidence(approvals + 1, corrections);
        }
        public PreferenceConfidence withCorrection() {
            return new PreferenceConfidence(approvals, corrections + 1);
        }
        public float confidence() {
            int total = approvals + corrections;
            if (total == 0) return 0.5f;
            return (float) approvals / total;
        }
    }

    public record ReflectionEntry(String summary, long tick) {}

    public record MemoryConfidence(float confidence, long lastVerifiedTick, int verificationCount) {
        public MemoryConfidence withVerification(long tick) {
            float newConf = Math.min(1.0f, confidence + 0.15f);
            return new MemoryConfidence(newConf, tick, verificationCount + 1);
        }
        public MemoryConfidence withDecay(long currentTick, long decayIntervalTicks) {
            if (lastVerifiedTick < 0 || currentTick <= lastVerifiedTick) return this;
            long elapsed = currentTick - lastVerifiedTick;
            long periods = elapsed / decayIntervalTicks;
            if (periods <= 0) return this;
            // Linear decay: lose 0.05 per period (6000 ticks)
            float decayed = Math.max(0f, confidence - periods * 0.05f);
            return new MemoryConfidence(decayed, lastVerifiedTick, verificationCount);
        }
        public MemoryConfidence invalidated(long tick) {
            return new MemoryConfidence(0f, tick, verificationCount);
        }
    }

    public record FailureConfidence(int occurrences, long lastOccurrenceTick) {
        public FailureConfidence withOccurrence(long tick) {
            return new FailureConfidence(occurrences + 1, tick);
        }
        public boolean isReliable(long currentTick) {
            // Reliable if 2+ occurrences within last 24000 ticks (20 minutes)
            return occurrences >= 2 && (currentTick - lastOccurrenceTick) < 24000;
        }
    }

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
    // Route Heatmap Learning
    // ═════════════════════════════════════════════════════════════════════════

    public void recordRouteSuccess(BlockPos from, BlockPos to) {
        if (from == null || to == null) return;
        routeRecords.add(new RouteRecord(from.toImmutable(), to.toImmutable(), true, null, 0L));
        if (routeRecords.size() > MAX_ROUTE_RECORDS) {
            routeRecords.subList(0, routeRecords.size() - MAX_ROUTE_RECORDS).clear();
        }
    }

    public void recordRouteFailure(BlockPos stuckAt, String reason) {
        if (stuckAt == null) return;
        routeRecords.add(new RouteRecord(stuckAt.toImmutable(), stuckAt.toImmutable(), false,
            reason != null ? reason : "stuck", 0L));
        if (routeRecords.size() > MAX_ROUTE_RECORDS) {
            routeRecords.subList(0, routeRecords.size() - MAX_ROUTE_RECORDS).clear();
        }
    }

    /**
     * Returns a confidence score (0-1) for routing between two positions.
     * 1.0 = no known failures nearby, 0.0 = many recent failures on this path.
     * Checks both endpoints and the midpoint for proximity to known failure spots.
     */
    public float routeConfidence(BlockPos from, BlockPos to) {
        if (from == null || to == null) return 1.0f;
        int failNear = 0;
        int successNear = 0;
        // Check route records near either endpoint or midpoint
        BlockPos mid = new BlockPos((from.getX() + to.getX()) / 2,
            (from.getY() + to.getY()) / 2, (from.getZ() + to.getZ()) / 2);
        for (RouteRecord r : routeRecords) {
            boolean nearFrom = r.from().isWithinDistance(from, 10.0) || r.to().isWithinDistance(from, 10.0);
            boolean nearTo = r.from().isWithinDistance(to, 10.0) || r.to().isWithinDistance(to, 10.0);
            boolean nearMid = r.from().isWithinDistance(mid, 10.0);
            if (nearFrom || nearTo || nearMid) {
                if (r.success()) successNear++;
                else failNear++;
            }
        }
        int total = failNear + successNear;
        if (total == 0) return 1.0f;
        return Math.max(0.1f, (float) successNear / total);
    }

    /**
     * Returns locations of recent route failures within a given radius.
     * Useful for alternative path planning.
     */
    public List<BlockPos> recentRouteFailures(BlockPos center, double radius, int limit) {
        if (center == null || radius <= 0) return List.of();
        List<BlockPos> result = new ArrayList<>();
        for (int i = routeRecords.size() - 1; i >= 0 && result.size() < limit; i--) {
            RouteRecord r = routeRecords.get(i);
            if (!r.success() && r.from().isWithinDistance(center, radius)) {
                result.add(r.from());
            }
        }
        return result;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Preference Confidence
    // ═════════════════════════════════════════════════════════════════════════

    public void recordPlayerCorrection(String skillName, String context) {
        if (skillName == null || skillName.isBlank()) return;
        preferenceConfidence.merge(skillName,
            new PreferenceConfidence(0, 1),
            (old, inc) -> old.withCorrection());
        // Also record as event for LLM context
        backend.record(MemoryEventType.EVALUATION,
            "preference:correction:" + skillName + (context != null ? ":" + context : ""),
            3, 0L, null);
    }

    public void recordPlayerApproval(String skillName, String context) {
        if (skillName == null || skillName.isBlank()) return;
        preferenceConfidence.merge(skillName,
            new PreferenceConfidence(1, 0),
            (old, inc) -> old.withApproval());
        backend.record(MemoryEventType.EVALUATION,
            "preference:approval:" + skillName + (context != null ? ":" + context : ""),
            2, 0L, null);
    }

    /**
     * Returns preference confidence for a skill (0-1).
     * 0.5 = no data, >0.5 = player generally approves, <0.5 = player often corrects.
     */
    public float preferenceConfidence(String skillName) {
        if (skillName == null) return 0.5f;
        PreferenceConfidence pc = preferenceConfidence.get(skillName);
        return pc == null ? 0.5f : pc.confidence();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Skill Prior (Bayesian-like success rate prior)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Returns a Bayesian-like prior for a skill based on historical success rate.
     * Uses Beta distribution approximation: (successes + 1) / (total + 2).
     * Returns 0.5 if no data (uninformative prior).
     */
    public float skillPrior(String skill) {
        if (skill == null) return 0.5f;
        SkillStatsEntry entry = skillStats.get(skill);
        if (entry == null) return 0.5f;
        int total = entry.successCount() + entry.failureCount();
        if (total == 0) return 0.5f;
        // Beta(a+1, b+1) mean = (a+1)/(a+b+2), Laplace smoothing
        return (float) (entry.successCount() + 1) / (total + 2);
    }

    /**
     * Returns a snapshot of all skill priors for skills with at least minTrials executions.
     */
    public Map<String, Float> allSkillPriors(int minTrials) {
        Map<String, Float> priors = new HashMap<>();
        skillStats.forEach((skill, entry) -> {
            int total = entry.successCount() + entry.failureCount();
            if (total >= minTrials) {
                priors.put(skill, skillPrior(skill));
            }
        });
        return priors;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Relevant Experience Retrieval
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Returns a concise description of relevant past experience for a skill.
     * Includes success rate, average duration, and recent failures with reasons.
     * Used by TaskPlanner to give the LLM context about past attempts.
     *
     * @param skillName The skill to look up
     * @param maxFailures Maximum number of recent failure reasons to include
     * @return A string summary, or empty if no relevant data
     */
    public String relevantExperience(String skillName, int maxFailures) {
        if (skillName == null || skillName.isBlank()) return "";
        SkillStatsEntry entry = skillStats.get(skillName);
        if (entry == null) return "";

        int total = entry.successCount() + entry.failureCount();
        if (total == 0) return "";

        StringBuilder sb = new StringBuilder();
        sb.append(skillName).append(": ");
        sb.append(entry.successCount()).append("/").append(total).append(" success");
        if (entry.avgDuration() > 0) {
            sb.append(", avg ").append(entry.avgDuration() / 20).append("s");
        }

        // Find recent failures for this skill
        List<String> failures = new ArrayList<>();
        for (int i = failureAtlas.size() - 1; i >= 0 && failures.size() < maxFailures; i--) {
            FailureEntry f = failureAtlas.get(i);
            if (f.skill().equals(skillName) && f.reason() != null && !f.reason().isBlank()) {
                failures.add(f.reason());
            }
        }
        if (!failures.isEmpty()) {
            sb.append(". recent issues: ").append(String.join("; ", failures));
        }

        // Include preference confidence if available
        float prefConf = preferenceConfidence(skillName);
        if (prefConf < 0.4f) {
            sb.append(". player often corrects this");
        } else if (prefConf > 0.7f && preferenceConfidence.containsKey(skillName)) {
            sb.append(". player approves");
        }

        return sb.toString();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Reflection Summaries
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Records a periodic reflection summary.
     * Called every 6000 ticks (~5 minutes) by CompanionBrainV2.
     */
    public void recordReflection(String summary, long tick) {
        if (summary == null || summary.isBlank()) return;
        reflections.add(new ReflectionEntry(summary, tick));
        if (reflections.size() > MAX_REFLECTIONS) {
            reflections.subList(0, reflections.size() - MAX_REFLECTIONS).clear();
        }
        // Also record in backend for event log retrieval
        backend.record(MemoryEventType.REFLECTION, summary, 3, tick, null);
    }

    /**
     * Returns the most recent reflection summaries.
     */
    public List<String> recentReflections(int count) {
        int size = reflections.size();
        int from = Math.max(0, size - count);
        return reflections.subList(from, size).stream()
            .map(ReflectionEntry::summary)
            .toList();
    }

    /**
     * Builds a reflection summary from recent skill stats.
     * Returns a brief Korean summary of what happened in the last period.
     */
    public String buildReflectionSummary(long currentTick, long periodTicks) {
        long cutoff = currentTick - periodTicks;
        int successes = 0;
        int failures = 0;
        Map<String, Integer> skillSuccessCounts = new HashMap<>();
        List<String> failReasons = new ArrayList<>();

        // Count outcomes from failure atlas (failures are always logged there)
        for (FailureEntry f : failureAtlas) {
            if (f.tick() >= cutoff) {
                failures++;
                if (f.reason() != null && failReasons.size() < 3) {
                    failReasons.add(f.skill() + ":" + f.reason());
                }
            }
        }

        // Count successes from skill stats difference
        // Since we don't have per-period deltas, summarize top skills by total volume
        for (Map.Entry<String, SkillStatsEntry> e : skillStats.entrySet()) {
            if (e.getValue().successCount() > 0) {
                skillSuccessCounts.put(e.getKey(), e.getValue().successCount());
                successes += e.getValue().successCount();
            }
        }

        if (successes == 0 && failures == 0) return "";

        StringBuilder sb = new StringBuilder();
        // Top 3 skills by success count
        List<Map.Entry<String, Integer>> topSkills = skillSuccessCounts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
            .limit(3)
            .toList();

        if (!topSkills.isEmpty()) {
            sb.append("최근 활동: ");
            for (int i = 0; i < topSkills.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(topSkills.get(i).getKey())
                  .append(" ").append(topSkills.get(i).getValue()).append("회");
            }
        }

        if (!failReasons.isEmpty()) {
            sb.append(". 실패: ");
            sb.append(String.join(", ", failReasons));
        }

        return sb.toString();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Failure Atlas Query (enhanced for learning)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Returns the number of recent failures for a skill at or near a location.
     * Used by AffordanceScorer to penalize repeat failures.
     */
    public int failureCountNear(String skill, BlockPos location, double radius, long minTick) {
        if (skill == null || location == null) return 0;
        int count = 0;
        for (FailureEntry f : failureAtlas) {
            if (f.skill().equals(skill) && f.tick() >= minTick
                    && f.location() != null && f.location().isWithinDistance(location, radius)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns all failure entries for a given skill, most recent first.
     */
    public List<FailureEntry> failuresForSkill(String skill, int limit) {
        if (skill == null) return List.of();
        List<FailureEntry> result = new ArrayList<>();
        for (int i = failureAtlas.size() - 1; i >= 0 && result.size() < limit; i--) {
            FailureEntry f = failureAtlas.get(i);
            if (f.skill().equals(skill)) {
                result.add(f);
            }
        }
        return result;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // POI Confidence & Decay
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Bumps POI confidence on visit/verification.
     * Creates a new confidence entry if none exists.
     */
    public void updatePoiConfidence(String label, long tick) {
        if (label == null || label.isBlank()) return;
        poiConfidence.merge(label,
            new MemoryConfidence(0.7f, tick, 1),
            (old, inc) -> old.withVerification(tick));
    }

    /**
     * Drops POI confidence to 0 (e.g., POI destroyed or contradicted).
     */
    public void invalidatePoi(String label, long tick) {
        if (label == null || label.isBlank()) return;
        MemoryConfidence existing = poiConfidence.get(label);
        if (existing != null) {
            poiConfidence.put(label, existing.invalidated(tick));
        } else {
            poiConfidence.put(label, new MemoryConfidence(0f, tick, 0));
        }
    }

    /**
     * Applies time-based decay to all POI confidence values.
     * Should be called periodically (every 1200 ticks from CompanionBrainV2).
     */
    public void decayAllConfidence(long tick) {
        poiConfidence.replaceAll((label, conf) ->
            conf.withDecay(tick, POI_DECAY_INTERVAL_TICKS));
    }

    /**
     * Returns only POIs whose confidence is at or above the given threshold.
     */
    public List<PoiEntry> getReliablePois(float minConfidence) {
        return backend.snapshotPointsOfInterest().stream()
            .filter(poi -> {
                MemoryConfidence mc = poiConfidence.get(poi.label());
                // POIs without explicit confidence tracking default to 0.5
                float conf = mc != null ? mc.confidence() : 0.5f;
                return conf >= minConfidence;
            })
            .map(poi -> new PoiEntry(poi.kind(), poi.label(), poi.position(),
                poi.lastSeenGameTime(), poi.sightings()))
            .toList();
    }

    /**
     * Returns the current confidence for a specific POI label, or 0.5 if untracked.
     */
    public float poiConfidence(String label) {
        if (label == null) return 0.5f;
        MemoryConfidence mc = poiConfidence.get(label);
        return mc != null ? mc.confidence() : 0.5f;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Failure Confidence
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Records a failure occurrence for confidence tracking.
     * Called alongside recordFailure to build up failure confidence.
     */
    public void recordFailureConfidence(String skill, BlockPos location, long tick) {
        if (skill == null) return;
        String key = failureConfidenceKey(skill, location);
        failureConfidenceMap.merge(key,
            new FailureConfidence(1, tick),
            (old, inc) -> old.withOccurrence(tick));
    }

    /**
     * Returns true if the failure at this skill+location is reliably confirmed
     * (multiple occurrences within a recent window).
     */
    public boolean isReliableFailure(String skill, BlockPos location, long currentTick) {
        if (skill == null) return false;
        String key = failureConfidenceKey(skill, location);
        FailureConfidence fc = failureConfidenceMap.get(key);
        return fc != null && fc.isReliable(currentTick);
    }

    private static String failureConfidenceKey(String skill, BlockPos location) {
        if (location == null) return skill;
        // Quantize to 8-block grid to cluster nearby failures
        int qx = (location.getX() >> 3) << 3;
        int qy = (location.getY() >> 3) << 3;
        int qz = (location.getZ() >> 3) << 3;
        return skill + "@" + qx + "," + qy + "," + qz;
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
    private static final String ROUTES_KEY = "Routes";
    private static final String PREF_CONFIDENCE_KEY = "PrefConfidence";
    private static final String REFLECTIONS_KEY = "Reflections";
    private static final String POI_CONFIDENCE_KEY = "PoiConfidence";
    private static final String FAILURE_CONFIDENCE_KEY = "FailureConfidence";
    private static final String STORED_ITEMS_KEY = "StoredItems";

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

        // Stored items (recent subset)
        NbtList storedList = new NbtList();
        int storedStart = Math.max(0, storedItems.size() - 200);
        for (int i = storedStart; i < storedItems.size(); i++) {
            StoredItemEntry s = storedItems.get(i);
            NbtCompound entry = new NbtCompound();
            entry.putString("Item", s.item());
            entry.putInt("Count", s.count());
            entry.putString("ChestPos", s.chestPos() != null ? s.chestPos() : "");
            entry.putLong("Tick", s.tick());
            storedList.add(entry);
        }
        nbt.put(STORED_ITEMS_KEY, storedList);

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

        // Route records (recent subset)
        NbtList routeList = new NbtList();
        int routeStart = Math.max(0, routeRecords.size() - 100);
        for (int i = routeStart; i < routeRecords.size(); i++) {
            RouteRecord r = routeRecords.get(i);
            NbtCompound entry = new NbtCompound();
            entry.putLong("From", r.from().asLong());
            entry.putLong("To", r.to().asLong());
            entry.putBoolean("Success", r.success());
            entry.putString("Reason", r.reason() != null ? r.reason() : "");
            entry.putLong("Tick", r.tick());
            routeList.add(entry);
        }
        nbt.put(ROUTES_KEY, routeList);

        // Preference confidence
        NbtList prefConfList = new NbtList();
        preferenceConfidence.forEach((skill, pc) -> {
            NbtCompound entry = new NbtCompound();
            entry.putString("Skill", skill);
            entry.putInt("Approvals", pc.approvals());
            entry.putInt("Corrections", pc.corrections());
            prefConfList.add(entry);
        });
        nbt.put(PREF_CONFIDENCE_KEY, prefConfList);

        // Reflections
        NbtList refList = new NbtList();
        int refStart = Math.max(0, reflections.size() - 10);
        for (int i = refStart; i < reflections.size(); i++) {
            ReflectionEntry r = reflections.get(i);
            NbtCompound entry = new NbtCompound();
            entry.putString("Summary", r.summary());
            entry.putLong("Tick", r.tick());
            refList.add(entry);
        }
        nbt.put(REFLECTIONS_KEY, refList);

        // POI confidence
        NbtList poiConfList = new NbtList();
        poiConfidence.forEach((label, mc) -> {
            NbtCompound entry = new NbtCompound();
            entry.putString("Label", label);
            entry.putFloat("Confidence", mc.confidence());
            entry.putLong("LastVerified", mc.lastVerifiedTick());
            entry.putInt("VerifyCount", mc.verificationCount());
            poiConfList.add(entry);
        });
        nbt.put(POI_CONFIDENCE_KEY, poiConfList);

        // Failure confidence
        NbtList failConfList = new NbtList();
        failureConfidenceMap.forEach((key, fc) -> {
            NbtCompound entry = new NbtCompound();
            entry.putString("Key", key);
            entry.putInt("Occurrences", fc.occurrences());
            entry.putLong("LastOccurrence", fc.lastOccurrenceTick());
            failConfList.add(entry);
        });
        nbt.put(FAILURE_CONFIDENCE_KEY, failConfList);

        // === Unfinished Tasks ===
        NbtList unfinishedList = new NbtList();
        for (UnfinishedTask task : unfinishedTasks) {
            NbtCompound taskTag = new NbtCompound();
            taskTag.putString("skill", task.skillName());
            taskTag.putString("desc", task.description() != null ? task.description() : "");
            taskTag.putString("args", task.args() != null ? task.args() : "");
            taskTag.putLong("started", task.startedTick());
            taskTag.putLong("suspended", task.suspendedTick());
            taskTag.putFloat("progress", task.progress());
            unfinishedList.add(taskTag);
        }
        nbt.put("UnfinishedTasks", unfinishedList);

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

        // Stored items
        storedItems.clear();
        if (nbt.contains(STORED_ITEMS_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(STORED_ITEMS_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                storedItems.add(new StoredItemEntry(
                    entry.getString("Item"),
                    entry.getInt("Count"),
                    entry.getString("ChestPos"),
                    entry.getLong("Tick")
                ));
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

        // Route records
        routeRecords.clear();
        if (nbt.contains(ROUTES_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(ROUTES_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                routeRecords.add(new RouteRecord(
                    BlockPos.fromLong(entry.getLong("From")),
                    BlockPos.fromLong(entry.getLong("To")),
                    entry.getBoolean("Success"),
                    entry.getString("Reason"),
                    entry.getLong("Tick")
                ));
            }
        }

        // Preference confidence
        preferenceConfidence.clear();
        if (nbt.contains(PREF_CONFIDENCE_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(PREF_CONFIDENCE_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                preferenceConfidence.put(entry.getString("Skill"),
                    new PreferenceConfidence(entry.getInt("Approvals"), entry.getInt("Corrections")));
            }
        }

        // Reflections
        reflections.clear();
        if (nbt.contains(REFLECTIONS_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(REFLECTIONS_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                reflections.add(new ReflectionEntry(entry.getString("Summary"), entry.getLong("Tick")));
            }
        }

        // POI confidence
        poiConfidence.clear();
        if (nbt.contains(POI_CONFIDENCE_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(POI_CONFIDENCE_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                poiConfidence.put(entry.getString("Label"),
                    new MemoryConfidence(
                        entry.getFloat("Confidence"),
                        entry.getLong("LastVerified"),
                        entry.getInt("VerifyCount")
                    ));
            }
        }

        // Failure confidence
        failureConfidenceMap.clear();
        if (nbt.contains(FAILURE_CONFIDENCE_KEY, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(FAILURE_CONFIDENCE_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                failureConfidenceMap.put(entry.getString("Key"),
                    new FailureConfidence(
                        entry.getInt("Occurrences"),
                        entry.getLong("LastOccurrence")
                    ));
            }
        }

        // === Unfinished Tasks ===
        if (nbt.contains("UnfinishedTasks", NbtElement.LIST_TYPE)) {
            NbtList unfinishedList = nbt.getList("UnfinishedTasks", NbtElement.COMPOUND_TYPE);
            unfinishedTasks.clear();
            for (int i = 0; i < unfinishedList.size(); i++) {
                NbtCompound taskTag = unfinishedList.getCompound(i);
                if (!taskTag.contains("skill") || !taskTag.contains("started")) continue;
                unfinishedTasks.add(new UnfinishedTask(
                    taskTag.getString("skill"),
                    taskTag.getString("desc"),
                    taskTag.getString("args"),
                    taskTag.getLong("started"),
                    taskTag.getLong("suspended"),
                    taskTag.getFloat("progress")
                ));
            }
        }
    }

    // ── Internal helpers ────────────────────────────────────────────────────

    // ═════════════════════════════════════════════════════════════════════════
    // Unfinished Tasks (영역 B: 세션 지속성)
    // ═════════════════════════════════════════════════════════════════════════

    public record UnfinishedTask(String skillName, String description, String args,
                                  long startedTick, long suspendedTick, float progress) {}

    /** 미완료 작업을 등록한다. 스킬이 중단(suspend/cancel)될 때 호출. */
    public void recordUnfinishedTask(String skillName, String description, String args,
                                      long startedTick, long suspendedTick, float progress) {
        // 같은 스킬의 기존 미완료 작업 제거 (최신만 유지)
        unfinishedTasks.removeIf(t -> t.skillName().equals(skillName));
        unfinishedTasks.add(new UnfinishedTask(skillName, description, args,
                startedTick, suspendedTick, progress));
        while (unfinishedTasks.size() > MAX_UNFINISHED_TASKS) {
            unfinishedTasks.removeFirst();
        }
    }

    /** 미완료 작업 목록 (CommitmentIntentSource 연동용). */
    public List<UnfinishedTask> unfinishedTasks() {
        return List.copyOf(unfinishedTasks);
    }

    /** 미완료 작업 완료 처리. 해당 스킬이 성공적으로 끝났을 때 호출. */
    public void completeUnfinishedTask(String skillName) {
        unfinishedTasks.removeIf(t -> t.skillName().equals(skillName));
    }

    /**
     * 세션 요약을 생성한다. 약속, 미완료 작업, 최근 실패, 주요 스킬 통계를 포함.
     */
    public String generateSessionRecap(long currentTick) {
        StringBuilder recap = new StringBuilder();
        // Active promises
        List<String> promises = activePromises();
        if (!promises.isEmpty()) {
            recap.append("미이행 약속: ").append(String.join(", ", promises)).append(". ");
        }
        // Unfinished tasks
        if (!unfinishedTasks.isEmpty()) {
            recap.append("미완료 작업: ");
            for (UnfinishedTask t : unfinishedTasks) {
                recap.append(t.skillName()).append("(").append(String.format("%.0f%%", t.progress() * 100)).append(") ");
            }
            recap.append(". ");
        }
        // Recent failures
        long recentThreshold = currentTick - 6000;
        long recentFailures = failureAtlas.stream().filter(f -> f.tick() > recentThreshold).count();
        if (recentFailures > 0) {
            recap.append("최근 실패: ").append(recentFailures).append("건. ");
        }
        // Skill stats summary
        var topSkills = skillStats.entrySet().stream()
            .sorted((a, b) -> Integer.compare(b.getValue().successCount() + b.getValue().failureCount(), a.getValue().successCount() + a.getValue().failureCount()))
            .limit(3).toList();
        if (!topSkills.isEmpty()) {
            recap.append("주요 스킬: ");
            for (var e : topSkills) {
                recap.append(e.getKey()).append("(성공률 ").append(String.format("%.0f%%", e.getValue().successRate() * 100)).append(") ");
            }
        }
        return recap.toString().trim();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Retrieval Layers (영역 B: 계층 분리)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Hot path용 최소 retrieval.
     * bounded summary, exact lookup만. 5ms 이내 보장.
     */
    public HotPathMemory getForHotPath() {
        return new HotPathMemory(
            activePromises(),
            failureAtlas.size(),
            preferences.getOrDefault("report_style", "normal"),
            borrowedItems.isEmpty() ? null : borrowedItems.keySet().iterator().next()
        );
    }

    /**
     * Autonomy loop용 풍부한 retrieval.
     * compact summary + relevant details. 50ms 이내 권장.
     */
    public AutonomyMemory getForAutonomy() {
        List<PromiseEntry> unfulfilled = promises.stream()
            .filter(p -> !p.fulfilled()).toList();
        List<FailureEntry> recentFailures = failureAtlas.stream()
            .sorted(Comparator.comparingLong(FailureEntry::tick).reversed())
            .limit(10).toList();
        Map<String, SkillStatsEntry> topSkills = new HashMap<>();
        skillStats.entrySet().stream()
            .sorted(Comparator.comparingInt(e -> -(e.getValue().successCount() + e.getValue().failureCount())))
            .limit(10)
            .forEach(e -> topSkills.put(e.getKey(), e.getValue()));

        return new AutonomyMemory(unfulfilled, recentFailures, topSkills,
            new HashMap<>(borrowedItems), new HashMap<>(preferences));
    }

    /**
     * Dialogue용 사회적 기억 retrieval.
     * SharedTruth + social memory만.
     */
    public DialogueMemory getForDialogue() {
        return new DialogueMemory(
            activePromises(),
            preferences.getOrDefault("tone", "friendly"),
            preferences.getOrDefault("verbosity", "normal"),
            reflections.isEmpty() ? "" : reflections.get(reflections.size() - 1).summary()
        );
    }

    // ── Retrieval Layer Records ──

    public record HotPathMemory(List<String> activePromises, int failureCount,
                                 String reportStyle, String pendingItemReturn) {}

    public record AutonomyMemory(List<PromiseEntry> unfulfilledPromises,
                                  List<FailureEntry> recentFailures,
                                  Map<String, SkillStatsEntry> topSkillStats,
                                  Map<String, Integer> borrowedItems,
                                  Map<String, String> preferences) {}

    public record DialogueMemory(List<String> activePromises, String tone,
                                  String verbosity, String lastReflection) {}

    // ═════════════════════════════════════════════════════════════════════════
    // Autonomy Integration (영역 A+B 연동)
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * 미이행 약속 목록 (CommitmentIntentSource 연동용).
     */
    public List<PromiseEntry> unfulfilledPromises() {
        return promises.stream().filter(p -> !p.fulfilled()).toList();
    }

    /**
     * 특정 위치 근처의 실패 횟수 (ReactiveIntentSource / AutonomousIntentSource 연동용).
     * 기존 failureCountNear()의 래핑.
     */
    public boolean isHighFailureArea(String skill, BlockPos location, long currentTick) {
        return failureCountNear(skill, location, 10.0, currentTick - 12000) >= 3;
    }

    /**
     * 스킬 성공률 (IntentScore feasibility 보정용).
     */
    public float skillSuccessRate(String skill) {
        SkillStatsEntry stats = skillStats.get(skill);
        return stats != null ? stats.successRate() : 0.5f; // 기본 50%
    }

    /**
     * 스킬 평균 소요시간 (PlanCompiler timeout 보정용).
     */
    public int skillAvgDuration(String skill) {
        SkillStatsEntry stats = skillStats.get(skill);
        return stats != null ? stats.avgDuration() : 200; // 기본 10초
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Internal helpers
    // ═════════════════════════════════════════════════════════════════════════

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
