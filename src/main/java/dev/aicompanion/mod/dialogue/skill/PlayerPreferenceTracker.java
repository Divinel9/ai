package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class PlayerPreferenceTracker {
    public static final int PREFERENCE_ANALYSIS_WINDOW = 50;

    private static final String NBT_LENGTHS = "RecentLengths";
    private static final String NBT_TOPICS = "TopicCounts";
    private static final String NBT_HOURS = "HourCounts";
    private static final String NBT_LAST_STATUS = "LastStatus";

    private final Deque<Integer> recentMessageLengths = new ArrayDeque<>();
    private final Map<String, Integer> topicCounts = new LinkedHashMap<>();
    private final Map<Integer, Integer> hourCounts = new LinkedHashMap<>();
    private String lastStatus = "dialogue.preference:idle";

    public void observeMessage(String message, long tick) {
        String normalized = normalize(message);
        if (normalized.isBlank()) {
            return;
        }
        this.recentMessageLengths.addLast(normalized.length());
        while (this.recentMessageLengths.size() > PREFERENCE_ANALYSIS_WINDOW) {
            this.recentMessageLengths.removeFirst();
        }
        String topic = detectTopic(normalized);
        this.topicCounts.merge(topic, 1, Integer::sum);
        int hour = (int) ((Math.max(0L, tick) / 1000L) % 24L);
        this.hourCounts.merge(hour, 1, Integer::sum);
        this.lastStatus = "dialogue.preference:topic=" + topic + ":mode=" + responseMode();
    }

    public String responseMode() {
        if (this.recentMessageLengths.isEmpty()) {
            return "balanced";
        }
        double average = this.recentMessageLengths.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
        if (average <= 12.0D) {
            return "concise";
        }
        if (average >= 32.0D) {
            return "detailed";
        }
        return "balanced";
    }

    public String preferredTopic() {
        return this.topicCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("general");
    }

    public int preferredHour() {
        return this.hourCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(-1);
    }

    public boolean isActiveHour(long tick) {
        int preferred = preferredHour();
        int current = (int) ((Math.max(0L, tick) / 1000L) % 24L);
        return preferred >= 0 && preferred == current;
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtList lengths = new NbtList();
        for (Integer length : this.recentMessageLengths) {
            lengths.add(NbtString.of(String.valueOf(length)));
        }
        nbt.put(NBT_LENGTHS, lengths);
        NbtCompound topics = new NbtCompound();
        this.topicCounts.forEach(topics::putInt);
        nbt.put(NBT_TOPICS, topics);
        NbtCompound hours = new NbtCompound();
        this.hourCounts.forEach((hour, count) -> hours.putInt(String.valueOf(hour), count));
        nbt.put(NBT_HOURS, hours);
        nbt.putString(NBT_LAST_STATUS, this.lastStatus);
    }

    public void readNbt(NbtCompound nbt) {
        this.recentMessageLengths.clear();
        this.topicCounts.clear();
        this.hourCounts.clear();
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_LENGTHS, NbtElement.LIST_TYPE)) {
            NbtList lengths = nbt.getList(NBT_LENGTHS, NbtElement.STRING_TYPE);
            for (int index = 0; index < lengths.size(); index++) {
                try {
                    this.recentMessageLengths.addLast(Integer.parseInt(lengths.getString(index)));
                } catch (RuntimeException ignored) {
                }
            }
        }
        if (nbt.contains(NBT_TOPICS)) {
            NbtCompound topics = nbt.getCompound(NBT_TOPICS);
            for (String key : topics.getKeys()) {
                this.topicCounts.put(key, topics.getInt(key));
            }
        }
        if (nbt.contains(NBT_HOURS)) {
            NbtCompound hours = nbt.getCompound(NBT_HOURS);
            for (String key : hours.getKeys()) {
                try {
                    this.hourCounts.put(Integer.parseInt(key), hours.getInt(key));
                } catch (RuntimeException ignored) {
                }
            }
        }
        this.lastStatus = nbt.contains(NBT_LAST_STATUS) ? normalize(nbt.getString(NBT_LAST_STATUS)) : "dialogue.preference:idle";
    }

    private static String detectTopic(String message) {
        if (RegistryLexicon.matchesCombatMisc(message) || RegistryLexicon.matchesCombatStyle(message) || RegistryLexicon.matchesAttack(message)) {
            return "combat";
        }
        if (RegistryLexicon.matchesBuildStructure(message) || RegistryLexicon.matchesBuildHere(message) || RegistryLexicon.matchesBuildingContext(message)) {
            return "building";
        }
        if (RegistryLexicon.matchesGather(message) || RegistryLexicon.matchesResourceAreaSearch(message)) {
            return "resource";
        }
        if (RegistryLexicon.matchesExploration(message) || RegistryLexicon.matchesExploreContext(message) || RegistryLexicon.matchesLocationPronouns(message)) {
            return "exploration";
        }
        if (RegistryLexicon.matchesTrade(message) || RegistryLexicon.matchesOpenTrade(message)) {
            return "trade";
        }
        return "general";
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
