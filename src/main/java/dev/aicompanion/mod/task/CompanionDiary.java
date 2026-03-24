package dev.aicompanion.mod.task;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class CompanionDiary {
    private static final int MAX_DIARY_ENTRIES = 30;
    private static final int EVENTS_PER_DAY_LIMIT = 20;
    private static final String NBT_KEY = "CompanionDiary";
    private static final String ENTRIES_KEY = "Entries";
    private static final String CURRENT_DAY_KEY = "CurrentDay";
    private static final String LAST_EVENT_KEY = "LastEvent";
    private static final String LAST_SUMMARY_KEY = "LastSummary";

    private final Deque<DiaryEntry> entries = new ArrayDeque<>();
    private final List<DiaryEvent> currentDayEvents = new ArrayList<>();
    private long currentDay = Long.MIN_VALUE;
    private String lastEventCode = "";
    private String lastSummary = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long worldDay = companion.getWorld().getTimeOfDay() / 24000L;
        if (this.currentDay == Long.MIN_VALUE) {
            this.currentDay = worldDay;
        }
        if (worldDay != this.currentDay) {
            closeDay(companion);
            this.currentDay = worldDay;
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (summary != null && !summary.isBlank() && !summary.equals(this.lastEventCode)) {
            recordEvent(classify(summary), summary, companion.getWorld().getTime());
            this.lastEventCode = summary;
        }
    }

    public void recordEvent(String type, String detail) {
        recordEvent(type, detail, 0L);
    }

    public void recordEvent(String type, String detail, long tick) {
        String safeType = safe(type, "general");
        String safeDetail = safe(detail, "");
        if (safeDetail.isBlank()) {
            return;
        }
        if (this.currentDayEvents.size() >= EVENTS_PER_DAY_LIMIT) {
            return;
        }
        this.currentDayEvents.add(new DiaryEvent(safeType, safeDetail, Math.max(0L, tick)));
    }

    public String generateDailySummary(CompanionEntity companion) {
        if (companion == null || this.currentDay == Long.MIN_VALUE) {
            return this.lastSummary;
        }
        long dayStart = this.currentDay * 24000L;
        long dayEnd = dayStart + 23999L;
        String memorySummary = companion.getMemorySystem().generateDailyDiary(dayStart, dayEnd);
        String highlights = this.currentDayEvents.stream()
            .limit(3)
            .map(event -> event.type() + "=" + sanitize(event.detail()))
            .reduce((left, right) -> left + "|" + right)
            .orElse("quiet_day");
        this.lastSummary = "diary:day=" + this.currentDay + ":events=" + this.currentDayEvents.size()
            + ":highlights=" + highlights
            + ":memory=" + sanitize(memorySummary);
        return this.lastSummary;
    }

    public List<String> getDiaryEntries(int days) {
        int limit = Math.max(1, days);
        return this.entries.stream()
            .sorted((left, right) -> Long.compare(right.day(), left.day()))
            .limit(limit)
            .map(DiaryEntry::summary)
            .toList();
    }

    public void writeNbt(NbtCompound parent) {
        NbtCompound diary = new NbtCompound();
        diary.putLong(CURRENT_DAY_KEY, this.currentDay);
        diary.putString(LAST_EVENT_KEY, this.lastEventCode);
        diary.putString(LAST_SUMMARY_KEY, this.lastSummary);
        NbtList list = new NbtList();
        for (DiaryEntry entry : this.entries) {
            list.add(entry.toNbt());
        }
        diary.put(ENTRIES_KEY, list);
        parent.put(NBT_KEY, diary);
    }

    public void readNbt(NbtCompound parent) {
        this.entries.clear();
        this.currentDayEvents.clear();
        if (parent == null || !parent.contains(NBT_KEY)) {
            return;
        }
        NbtCompound diary = parent.getCompound(NBT_KEY);
        this.currentDay = diary.contains(CURRENT_DAY_KEY) ? diary.getLong(CURRENT_DAY_KEY) : Long.MIN_VALUE;
        this.lastEventCode = diary.getString(LAST_EVENT_KEY);
        this.lastSummary = diary.getString(LAST_SUMMARY_KEY);
        NbtList list = diary.getList(ENTRIES_KEY, NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < list.size(); index++) {
            this.entries.addLast(DiaryEntry.fromNbt(list.getCompound(index)));
        }
    }

    private void closeDay(CompanionEntity companion) {
        String summary = generateDailySummary(companion);
        this.entries.addFirst(new DiaryEntry(this.currentDay, summary, List.copyOf(this.currentDayEvents)));
        while (this.entries.size() > MAX_DIARY_ENTRIES) {
            this.entries.removeLast();
        }
        this.currentDayEvents.clear();
    }

    private static String classify(String detail) {
        String normalized = safe(detail, "").toLowerCase(Locale.ROOT);
        if (normalized.startsWith("combat:")) {
            return "combat";
        }
        if (normalized.startsWith("dig:") || normalized.startsWith("mine:")) {
            return "mining";
        }
        if (normalized.startsWith("build:")) {
            return "building";
        }
        if (normalized.startsWith("discovery:") || normalized.startsWith("secret_discovery:")) {
            return "exploration";
        }
        return "routine";
    }

    private static String sanitize(String value) {
        String safe = safe(value, "none");
        return safe.replace(' ', '_');
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private record DiaryEvent(String type, String detail, long tick) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Type", this.type);
            nbt.putString("Detail", this.detail);
            nbt.putLong("Tick", this.tick);
            return nbt;
        }

        static DiaryEvent fromNbt(NbtCompound nbt) {
            return new DiaryEvent(nbt.getString("Type"), nbt.getString("Detail"), nbt.getLong("Tick"));
        }
    }

    private record DiaryEntry(long day, String summary, List<DiaryEvent> events) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("Day", this.day);
            nbt.putString("Summary", this.summary);
            NbtList eventsNbt = new NbtList();
            for (DiaryEvent event : this.events) {
                eventsNbt.add(event.toNbt());
            }
            nbt.put("Events", eventsNbt);
            return nbt;
        }

        static DiaryEntry fromNbt(NbtCompound nbt) {
            NbtList eventsNbt = nbt.getList("Events", NbtElement.COMPOUND_TYPE);
            List<DiaryEvent> events = new ArrayList<>();
            for (int index = 0; index < eventsNbt.size(); index++) {
                events.add(DiaryEvent.fromNbt(eventsNbt.getCompound(index)));
            }
            return new DiaryEntry(nbt.getLong("Day"), nbt.getString("Summary"), events);
        }
    }
}
