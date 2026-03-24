package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.memory.tagging.MemoryTagger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class SemanticTagIndex {
    public static final int MAX_TAGS_PER_MEMORY = 5;
    public static final int AUTO_TAG_MAX = 3;
    public static final int DEFAULT_MAX_RESULTS = 10;
    public static final int MAX_INDEX_SIZE = 4096;
    public static final int MAX_TAGS_PER_EVENT = 8;
    public static final int MAX_QUERY_RESULTS = 32;
    public static final String TAG_COMBAT = "tag.combat";
    public static final String TAG_BUILD = "tag.build";
    public static final String TAG_GATHER = "tag.gather";
    public static final String TAG_SOCIAL = "tag.social";
    public static final String TAG_DANGER = "tag.danger";
    public static final String TAG_EXPLORE = "tag.explore";
    public static final String TAG_DISCOVERY = "tag.discovery";

    private final Map<String, LinkedHashSet<MemoryEvent>> memoriesByTag = new LinkedHashMap<>();
    private final Map<String, LinkedHashSet<String>> eventIdsByTag = new LinkedHashMap<>();

    public void indexMemory(MemoryEvent event, List<String> tags) {
        if (event == null || tags == null || tags.isEmpty()) {
            return;
        }
        LinkedHashSet<String> normalizedTags = new LinkedHashSet<>();
        for (String tag : tags) {
            String normalized = normalizeTag(tag);
            if (!normalized.isBlank()) {
                normalizedTags.add(normalized);
            }
            if (normalizedTags.size() >= MAX_TAGS_PER_MEMORY) {
                break;
            }
        }
        for (String tag : normalizedTags) {
            this.memoriesByTag.computeIfAbsent(tag, ignored -> new LinkedHashSet<>()).add(event);
        }
    }

    public List<MemoryEvent> searchByTag(String tag, int maxResults) {
        String normalized = normalizeQueryTag(tag);
        if (normalized.isBlank()) {
            return List.of();
        }
        int limit = maxResults > 0 ? maxResults : DEFAULT_MAX_RESULTS;
        if (normalized.contains("*")) {
            String prefix = normalized.substring(0, normalized.indexOf('*'));
            return this.memoriesByTag.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(prefix))
                .flatMap(entry -> entry.getValue().stream())
                .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
                .distinct()
                .limit(limit)
                .toList();
        }
        return this.memoriesByTag.getOrDefault(normalized, new LinkedHashSet<>()).stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(limit)
            .toList();
    }

    public List<String> autoTag(MemoryEvent event) {
        if (event == null) {
            return List.of();
        }
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        for (String inferred : MemoryTagger.inferTags(event)) {
            String normalized = normalizeTag(inferred);
            if (!normalized.isBlank()) {
                tags.add(normalized);
            }
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        if (summary.contains("discover") || summary.contains("milestone") || summary.contains("rare")) {
            tags.add(TAG_DISCOVERY);
        }
        if (summary.contains("hazard") || summary.contains("danger")) {
            tags.add(TAG_DANGER);
        }
        if (summary.startsWith("env:") || summary.contains("explore") || summary.contains("scout")) {
            tags.add(TAG_EXPLORE);
        }
        if (event.type() == MemoryEventType.HAZARD) {
            tags.add(TAG_COMBAT);
            tags.add(TAG_DANGER);
        }
        if (event.type() == MemoryEventType.POINT_OF_INTEREST) {
            tags.add(TAG_DISCOVERY);
        }
        addHierarchicalTags(tags, event, summary);
        return new ArrayList<>(tags).subList(0, Math.min(tags.size(), AUTO_TAG_MAX));
    }

    public void clear() {
        this.memoriesByTag.clear();
        this.eventIdsByTag.clear();
    }

    private static String normalizeTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return "";
        }
        String normalized = tag.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "combat", TAG_COMBAT -> TAG_COMBAT;
            case "build", TAG_BUILD -> TAG_BUILD;
            case "gather", TAG_GATHER -> TAG_GATHER;
            case "social", TAG_SOCIAL -> TAG_SOCIAL;
            case "danger", TAG_DANGER -> TAG_DANGER;
            case "explore", TAG_EXPLORE -> TAG_EXPLORE;
            case "discovery", TAG_DISCOVERY -> TAG_DISCOVERY;
            default -> normalized.startsWith("tag.") ? normalized : "";
        };
    }

    public void indexEvent(MemoryEvent event, List<String> tags) {
        if (event == null || tags == null || tags.isEmpty()) {
            return;
        }
        String eventId = event.type().name() + ":" + event.gameTime() + ":" + event.summary();
        LinkedHashSet<String> normalizedTags = new LinkedHashSet<>();
        for (String tag : tags) {
            String normalized = normalizeTag(tag);
            if (!normalized.isBlank()) {
                normalizedTags.add(normalized);
            }
            if (normalizedTags.size() >= MAX_TAGS_PER_EVENT) {
                break;
            }
        }
        for (String tag : normalizedTags) {
            this.eventIdsByTag.computeIfAbsent(tag, ignored -> new LinkedHashSet<>()).add(eventId);
        }
        while (this.eventIdsByTag.values().stream().mapToInt(Set::size).sum() > MAX_INDEX_SIZE) {
            String firstTag = this.eventIdsByTag.keySet().iterator().next();
            LinkedHashSet<String> ids = this.eventIdsByTag.get(firstTag);
            if (ids == null || ids.isEmpty()) {
                this.eventIdsByTag.remove(firstTag);
                continue;
            }
            String oldestId = ids.iterator().next();
            ids.remove(oldestId);
            if (ids.isEmpty()) {
                this.eventIdsByTag.remove(firstTag);
            }
        }
    }

    public List<String> queryByTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        List<String> normalized = tags.stream().map(SemanticTagIndex::normalizeTag).filter(tag -> !tag.isBlank()).toList();
        if (normalized.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> intersection = null;
        for (String tag : normalized) {
            LinkedHashSet<String> ids = this.eventIdsByTag.getOrDefault(tag, new LinkedHashSet<>());
            if (intersection == null) {
                intersection = new LinkedHashSet<>(ids);
            } else {
                intersection.retainAll(ids);
            }
        }
        if (intersection == null || intersection.isEmpty()) {
            return List.of();
        }
        return intersection.stream().limit(MAX_QUERY_RESULTS).toList();
    }

    public List<MemoryEvent> findByTagPattern(String tagPattern, int maxResults) {
        return searchByTag(tagPattern, maxResults);
    }

    private static void addHierarchicalTags(Set<String> tags, MemoryEvent event, String summary) {
        if (event.type() == MemoryEventType.HAZARD || event.type() == MemoryEventType.COMBAT) {
            tags.add("tag.combat.mob");
            if (summary.contains("creeper")) {
                tags.add("tag.combat.mob.creeper");
            } else if (summary.contains("skeleton")) {
                tags.add("tag.combat.mob.skeleton");
            } else if (summary.contains("zombie")) {
                tags.add("tag.combat.mob.zombie");
            } else if (summary.contains("spider")) {
                tags.add("tag.combat.mob.spider");
            }
        }
        if (summary.contains("diamond")) {
            tags.add("tag.resource.ore.diamond");
        } else if (summary.contains("iron")) {
            tags.add("tag.resource.ore.iron");
        } else if (summary.contains("coal")) {
            tags.add("tag.resource.ore.coal");
        } else if (summary.contains("redstone")) {
            tags.add("tag.resource.ore.redstone");
        }
        if (event.type() == MemoryEventType.BUILD || summary.contains("roof") || summary.contains("wall") || summary.contains("foundation")) {
            tags.add("tag.build.structure");
        }
        if (event.type() == MemoryEventType.POINT_OF_INTEREST) {
            tags.add("tag.explore.poi");
        }
    }

    private static String normalizeQueryTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return "";
        }
        String normalized = tag.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("*")) {
            return switch (normalized) {
                case "combat.*" -> "tag.combat.*";
                case "build.*" -> "tag.build.*";
                case "gather.*" -> "tag.gather.*";
                case "danger.*" -> "tag.danger.*";
                case "explore.*" -> "tag.explore.*";
                case "discovery.*" -> "tag.discovery.*";
                default -> normalized.startsWith("tag.") ? normalized : "";
            };
        }
        return normalizeTag(normalized);
    }
}
