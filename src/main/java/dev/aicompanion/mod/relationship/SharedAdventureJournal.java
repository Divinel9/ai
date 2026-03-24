package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Journal of shared adventures.
 * Records significant events that can be referenced in dialogue,
 * e.g. "Remember when we fought the Wither?"
 */
public final class SharedAdventureJournal {
    private static final int MAX_ENTRIES = 100;

    private final Deque<JournalEntry> entries = new ArrayDeque<>();

    public String recordEvent(String eventType, String description, long gameTick) {
        try {
            if (eventType == null || eventType.isBlank()) {
                return "journal:error:no_event_type";
            }
            String desc = description != null ? description : eventType;
            entries.addLast(new JournalEntry(eventType, desc, gameTick, System.currentTimeMillis()));
            while (entries.size() > MAX_ENTRIES) {
                entries.removeFirst();
            }
            return "journal:recorded:" + eventType;
        } catch (Exception e) {
            return "journal:error:" + e.getMessage();
        }
    }

    public String recordBossFight(String bossName, boolean victory, long gameTick) {
        try {
            String result = victory ? "victory" : "defeat";
            String desc = "Fought " + bossName + " - " + result;
            return recordEvent("boss_fight", desc, gameTick);
        } catch (Exception e) {
            return "journal:error:" + e.getMessage();
        }
    }

    public String recordExploration(String locationName, long gameTick) {
        try {
            return recordEvent("exploration", "Explored " + locationName, gameTick);
        } catch (Exception e) {
            return "journal:error:" + e.getMessage();
        }
    }

    public String recordBuild(String structureType, long gameTick) {
        try {
            return recordEvent("build", "Built " + structureType, gameTick);
        } catch (Exception e) {
            return "journal:error:" + e.getMessage();
        }
    }

    public List<JournalEntry> getRecentEntries(int count) {
        try {
            List<JournalEntry> all = List.copyOf(entries);
            int start = Math.max(0, all.size() - count);
            return all.subList(start, all.size());
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<JournalEntry> getEntriesByType(String eventType) {
        try {
            return entries.stream()
                .filter(e -> e.eventType().equalsIgnoreCase(eventType))
                .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    public String getRandomMemory() {
        try {
            if (entries.isEmpty()) return "journal:no_memories";
            List<JournalEntry> all = List.copyOf(entries);
            JournalEntry entry = all.get((int) (Math.random() * all.size()));
            return "journal:memory:" + entry.description();
        } catch (Exception e) {
            return "journal:error:" + e.getMessage();
        }
    }

    public int entryCount() {
        return entries.size();
    }

    public String statusCode() {
        return "journal:entries=" + entries.size();
    }

    public record JournalEntry(String eventType, String description, long gameTick, long realTime) {}
}
