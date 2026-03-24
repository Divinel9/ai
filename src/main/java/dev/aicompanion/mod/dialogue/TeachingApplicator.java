package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class TeachingApplicator {
    public static final int DEFAULT_SUMMARY_TOPICS = 5;
    private static final String DEFAULT_TOPIC = "general";
    private static final String NBT_APPLIED_HISTORY = "TeachingAppliedHistory";
    private static final int MAX_APPLIED_HISTORY = 24;
    private static final String REPORT_APPLIED_KEY = "teaching.applied";
    private static final String REPORT_FAILED_KEY = "teaching.apply_failed";
    private static final String REQUEST_KEY = "teaching.request";
    private static final String SELF_LEARNED_KEY = "teaching.self_learned";
    private static final String SUMMARY_KEY = "teaching.summary";

    private final Deque<String> appliedHistory = new ArrayDeque<>();
    private CompanionEntity companion;
    private MemorySystem memorySystem;

    public TeachingApplicator() {
    }

    public TeachingApplicator(CompanionEntity companion) {
        bind(companion);
    }

    public TeachingApplicator bind(CompanionEntity companion) {
        this.companion = companion;
        this.memorySystem = companion == null ? null : companion.getMemorySystem();
        return this;
    }

    public boolean canApply(String topic, String situation) {
        if (this.memorySystem == null) {
            return false;
        }
        String normalizedTopic = sanitize(topic);
        String normalizedSituation = sanitize(situation);
        return !this.memorySystem.findTeachings(normalizedTopic).isEmpty()
            || (!normalizedSituation.isBlank() && !this.memorySystem.findTeachings(normalizedSituation).isEmpty());
    }

    public Optional<String> applyCombatTeaching(String topic) {
        String resolved = resolveTopic(topic, "combat");
        if (!canApply(resolved, "combat")) {
            return Optional.empty();
        }
        rememberApplied(resolved);
        return Optional.of("dialogue:teaching:apply:combat:topic=" + resolved);
    }

    public Optional<String> applyGatherTeaching(String topic) {
        String resolved = resolveTopic(topic, "resource");
        if (!canApply(resolved, "resource")) {
            return Optional.empty();
        }
        rememberApplied(resolved);
        return Optional.of("dialogue:teaching:apply:gather:topic=" + resolved);
    }

    public Optional<String> applyDangerTeaching(String topic) {
        String resolved = resolveTopic(topic, "danger");
        if (!canApply(resolved, "danger")) {
            return Optional.empty();
        }
        rememberApplied(resolved);
        return Optional.of("dialogue:teaching:apply:danger:topic=" + resolved);
    }

    public String reportApplication(String topic) {
        return ResponseTemplateLoader.get(REPORT_APPLIED_KEY, "dialogue:teaching:applied:" + sanitize(topic));
    }

    public String reportFailure(String topic) {
        return ResponseTemplateLoader.get(REPORT_FAILED_KEY, "dialogue:teaching:failed:" + sanitize(topic));
    }

    public List<String> getTeachingHistory() {
        if (this.memorySystem == null) {
            return List.of();
        }
        Set<String> topics = new LinkedHashSet<>();
        for (MemoryEvent event : this.memorySystem.findTeachings("")) {
            String topic = extractTeachingTopic(event.summary());
            if (!topic.isBlank()) {
                topics.add(topic);
            }
        }
        return List.copyOf(topics);
    }

    public Optional<String> generateQuestion(String situation) {
        String normalizedSituation = sanitize(situation);
        if (normalizedSituation.isBlank()) {
            return Optional.empty();
        }
        if (canApply(normalizedSituation, normalizedSituation)) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(REQUEST_KEY, "dialogue:teaching:question:" + normalizedSituation));
    }

    public String reportSelfLearning(String topic, String discovery) {
        String normalizedTopic = sanitize(topic);
        String normalizedDiscovery = sanitize(discovery);
        if (!normalizedTopic.isBlank()) {
            rememberApplied(normalizedTopic);
        }
        String base = ResponseTemplateLoader.get(SELF_LEARNED_KEY, "dialogue:teaching:self_learned:" + normalizedTopic);
        return normalizedDiscovery.isBlank() ? base : base + " " + normalizedDiscovery;
    }

    public String generateTeachingSummary(int maxTopics) {
        List<String> history = getTeachingHistory();
        if (history.isEmpty()) {
            return ResponseTemplateLoader.get(SUMMARY_KEY, "dialogue:teaching:summary:none");
        }
        int bounded = Math.max(1, maxTopics);
        String summary = String.join(",", history.stream().limit(bounded).toList());
        return ResponseTemplateLoader.get(SUMMARY_KEY, "dialogue:teaching:summary") + " " + summary;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtList list = new NbtList();
        this.appliedHistory.forEach(entry -> list.add(NbtString.of(entry)));
        nbt.put(NBT_APPLIED_HISTORY, list);
    }

    public void readNbt(NbtCompound nbt) {
        this.appliedHistory.clear();
        if (nbt == null || !nbt.contains(NBT_APPLIED_HISTORY)) {
            return;
        }
        NbtList list = nbt.getList(NBT_APPLIED_HISTORY, NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            rememberApplied(list.getString(i));
        }
    }

    public Optional<String> applyForSituation(String situation) {
        String normalized = sanitize(situation);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        if (normalized.contains("combat") || normalized.contains("danger")) {
            return applyCombatTeaching(normalized).or(() -> applyDangerTeaching(normalized));
        }
        if (normalized.contains("gather")
            || normalized.contains("resource")
            || normalized.contains("mine")
            || normalized.contains("dig")) {
            return applyGatherTeaching(normalized);
        }
        return applyDangerTeaching(normalized);
    }

    private void rememberApplied(String topic) {
        String normalized = sanitize(topic);
        if (normalized.isBlank()) {
            return;
        }
        this.appliedHistory.remove(normalized);
        this.appliedHistory.addLast(normalized);
        while (this.appliedHistory.size() > MAX_APPLIED_HISTORY) {
            this.appliedHistory.removeFirst();
        }
    }

    private String extractTeachingTopic(String summary) {
        String normalized = sanitize(summary);
        if (normalized.startsWith("teaching:")) {
            int equals = normalized.indexOf('=');
            if (equals > "teaching:".length()) {
                return sanitize(normalized.substring("teaching:".length(), equals));
            }
        }
        int marker = normalized.indexOf("topic=");
        if (marker >= 0) {
            int start = marker + "topic=".length();
            int end = normalized.indexOf(':', start);
            return sanitize(end < 0 ? normalized.substring(start) : normalized.substring(start, end));
        }
        return DEFAULT_TOPIC;
    }

    private String resolveTopic(String topic, String fallback) {
        String normalized = sanitize(topic);
        return normalized.isBlank() ? sanitize(fallback) : normalized;
    }

    private String sanitize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "_");
    }
}
