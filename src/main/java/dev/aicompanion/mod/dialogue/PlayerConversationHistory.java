package dev.aicompanion.mod.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import dev.aicompanion.mod.AiCompanionMod;

public final class PlayerConversationHistory {
    public static final int MAX_CONVERSATION_HISTORY = 20;
    public static final int MAX_HISTORY_TURNS = 5;
    public static final int MAX_SAVED_CONVERSATIONS = 50;
    public static final String HISTORY_NBT_KEY = "conversation_history";
    public static final int DEFAULT_RECENT_COUNT = 10;
    public static final int DEFAULT_CONTEXT_ENTRIES = 5;
    public static final int MAX_TOPICS = 5;
    public static final int PATTERN_ANALYSIS_MIN_SAMPLES = 20;

    private final ConcurrentMap<UUID, Deque<ConversationTurn>> historyByPlayer = new ConcurrentHashMap<>();

    public void addTurn(UUID playerUuid, ConversationTurn turn) {
        if (playerUuid == null || turn == null) {
            return;
        }
        Deque<ConversationTurn> history = this.historyByPlayer.computeIfAbsent(playerUuid, ignored -> new ArrayDeque<>());
        history.addLast(turn);
        while (history.size() > MAX_CONVERSATION_HISTORY) {
            history.removeFirst();
        }
    }

    public void recordExchange(String playerMessage, String companionResponse, long tick) {
        recordExchange(new UUID(0L, 0L), playerMessage, companionResponse, tick);
    }

    public void recordExchange(UUID playerUuid, String playerMessage, String companionResponse, long tick) {
        if (playerUuid == null) {
            return;
        }
        addTurn(playerUuid, new ConversationTurn(
            playerMessage == null ? "" : playerMessage,
            companionResponse == null ? "" : companionResponse,
            tick
        ));
    }

    public List<ConversationTurn> getHistory(UUID playerUuid) {
        Deque<ConversationTurn> history = playerUuid == null ? null : this.historyByPlayer.get(playerUuid);
        return history == null ? List.of() : List.copyOf(history);
    }

    public void clear(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        this.historyByPlayer.remove(playerUuid);
    }

    public void saveToNbt(NbtCompound nbt) {
        writeNbt(nbt);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList historyList = new NbtList();
        this.historyByPlayer.forEach((playerUuid, turns) -> turns.stream().limit(MAX_SAVED_CONVERSATIONS).forEach(turn -> {
            NbtCompound tag = new NbtCompound();
            tag.putString("player", playerUuid.toString());
            tag.putString("player_message", turn.playerMessage());
            tag.putString("companion_response", turn.companionResponse());
            tag.putLong("game_tick", turn.gameTick());
            historyList.add(tag);
        }));
        nbt.put(HISTORY_NBT_KEY, historyList);
    }

    public void loadFromNbt(NbtCompound nbt) {
        readNbt(nbt);
    }

    public void readNbt(NbtCompound nbt) {
        this.historyByPlayer.clear();
        if (nbt == null || !nbt.contains(HISTORY_NBT_KEY)) {
            return;
        }
        NbtList historyList = nbt.getList(HISTORY_NBT_KEY, NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < historyList.size(); index++) {
            try {
                NbtCompound tag = historyList.getCompound(index);
                String playerStr = tag.getString("player");
                if (playerStr == null || playerStr.isEmpty()) continue;
                UUID playerUuid = UUID.fromString(playerStr);
                addTurn(
                    playerUuid,
                    new ConversationTurn(
                        tag.getString("player_message"),
                        tag.getString("companion_response"),
                        tag.getLong("game_tick")
                    )
                );
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[PlayerConversationHistory] Swallowed exception", e); // Skip corrupted entries silently
            }
        }
    }

    public List<ConversationTurn> getRecentMessages(int count) {
        int limit = count <= 0 ? DEFAULT_RECENT_COUNT : count;
        return this.historyByPlayer.values().stream()
            .flatMap(Deque::stream)
            .sorted((left, right) -> Long.compare(right.gameTick(), left.gameTick()))
            .limit(limit)
            .toList();
    }

    public ConversationSummary getConversationSummary() {
        int totalTurns = this.historyByPlayer.values().stream().mapToInt(Deque::size).sum();
        long lastTick = this.historyByPlayer.values().stream()
            .flatMap(Deque::stream)
            .mapToLong(ConversationTurn::gameTick)
            .max()
            .orElse(0L);
        return new ConversationSummary(totalTurns, lastTick);
    }

    public PatternAnalysis analyzePlayerPatterns() {
        List<ConversationTurn> allTurns = this.historyByPlayer.values().stream().flatMap(Deque::stream).toList();
        boolean enoughSamples = allTurns.size() >= PATTERN_ANALYSIS_MIN_SAMPLES;
        double averageLength = allTurns.stream().mapToInt(turn -> turn.playerMessage().length()).average().orElse(0.0D);
        return new PatternAnalysis(enoughSamples, averageLength);
    }

    public String toPromptContext(int maxEntries) {
        int limit = maxEntries <= 0 ? DEFAULT_CONTEXT_ENTRIES : maxEntries;
        return getRecentMessages(limit).stream()
            .sorted((left, right) -> Long.compare(left.gameTick(), right.gameTick()))
            .map(turn -> "Player: " + safe(turn.playerMessage()) + "\nCompanion: " + safe(turn.companionResponse()))
            .reduce((left, right) -> left + "\n" + right)
            .orElse("");
    }

    public List<String> extractRecentTopics(int maxTopics) {
        int limit = maxTopics <= 0 ? MAX_TOPICS : maxTopics;
        LinkedHashSet<String> topics = new LinkedHashSet<>();
        for (ConversationTurn turn : getRecentMessages(MAX_CONVERSATION_HISTORY)) {
            collectTopic(topics, turn.playerMessage());
            collectTopic(topics, turn.companionResponse());
            if (topics.size() >= limit) {
                break;
            }
        }
        return topics.stream().limit(limit).toList();
    }

    public int getConversationFrequency(long windowTicks) {
        long latestTick = this.historyByPlayer.values().stream()
            .flatMap(Deque::stream)
            .mapToLong(ConversationTurn::gameTick)
            .max()
            .orElse(0L);
        return (int) this.historyByPlayer.values().stream()
            .flatMap(Deque::stream)
            .filter(turn -> latestTick - turn.gameTick() <= Math.max(0L, windowTicks))
            .count();
    }

    private void collectTopic(LinkedHashSet<String> topics, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        addIfPresent(topics, RegistryLexicon.resolveEntity(text));
        addIfPresent(topics, RegistryLexicon.resolveBlock(text));
        addIfPresent(topics, RegistryLexicon.resolveItem(text));
    }

    private void addIfPresent(LinkedHashSet<String> topics, String value) {
        if (value != null && !value.isBlank()) {
            topics.add(value);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record ConversationTurn(String playerMessage, String companionResponse, long gameTick) {
    }

    public record ConversationSummary(int totalTurns, long lastGameTick) {
    }

    public record PatternAnalysis(boolean enoughSamples, double averagePlayerMessageLength) {
    }
}
