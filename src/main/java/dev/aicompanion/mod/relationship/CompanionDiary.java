package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Daily diary entries for the companion.
 * Summarizes day's events, expresses opinions, tracks mood changes,
 * and produces personality-colored entries.
 */
public final class CompanionDiary {
    private static final int MAX_ENTRIES = 60;
    private static final int MAX_EVENTS_PER_DAY = 20;

    private final Deque<DiaryEntry> entries = new ArrayDeque<>();
    private final Deque<String> todayEvents = new ArrayDeque<>();
    private int currentDay = -1;
    private String currentMood = "neutral";

    public String recordDayEvent(String event, int gameDay) {
        try {
            if (event == null || event.isBlank()) return "diary:error:no_event";
            if (gameDay != currentDay) {
                if (currentDay >= 0) {
                    finalizeDayEntry(currentDay);
                }
                currentDay = gameDay;
                todayEvents.clear();
            }
            todayEvents.addLast(event);
            while (todayEvents.size() > MAX_EVENTS_PER_DAY) {
                todayEvents.removeFirst();
            }
            return "diary:event_recorded:day=" + gameDay;
        } catch (Exception e) {
            return "diary:error:" + e.getMessage();
        }
    }

    public String setMood(String mood) {
        try {
            if (mood == null || mood.isBlank()) return "diary:error:no_mood";
            String previousMood = currentMood;
            currentMood = mood;
            return "diary:mood_changed:from=" + previousMood + ":to=" + mood;
        } catch (Exception e) {
            return "diary:error:" + e.getMessage();
        }
    }

    public String finalizeDayEntry(int gameDay) {
        try {
            if (todayEvents.isEmpty()) return "diary:empty_day:" + gameDay;
            String summary = String.join(", ", todayEvents);
            String opinion = generateOpinion();
            DiaryEntry entry = new DiaryEntry(gameDay, summary, currentMood, opinion, todayEvents.size());
            entries.addLast(entry);
            while (entries.size() > MAX_ENTRIES) {
                entries.removeFirst();
            }
            todayEvents.clear();
            return "diary:day_finalized:" + gameDay + ":events=" + entry.eventCount();
        } catch (Exception e) {
            return "diary:error:" + e.getMessage();
        }
    }

    public List<DiaryEntry> getRecentEntries(int count) {
        try {
            List<DiaryEntry> all = List.copyOf(entries);
            int start = Math.max(0, all.size() - count);
            return all.subList(start, all.size());
        } catch (Exception e) {
            return List.of();
        }
    }

    public DiaryEntry getEntryForDay(int gameDay) {
        try {
            return entries.stream()
                .filter(e -> e.gameDay() == gameDay)
                .findFirst()
                .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    public int entryCount() {
        return entries.size();
    }

    public String currentMood() {
        return currentMood;
    }

    public String statusCode() {
        return "diary:entries=" + entries.size() + ":mood=" + currentMood + ":today_events=" + todayEvents.size();
    }

    private String generateOpinion() {
        try {
            int eventCount = todayEvents.size();
            if (eventCount >= 10) return "What an eventful day!";
            if (eventCount >= 5) return "A decent day.";
            if (eventCount >= 1) return "A quiet day.";
            return "Nothing happened today.";
        } catch (Exception e) {
            return "A day.";
        }
    }

    public record DiaryEntry(int gameDay, String summary, String mood, String opinion, int eventCount) {}
}
