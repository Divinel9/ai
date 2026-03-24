package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 과거 대화 참조 시스템.
 * 대화 주제를 추적하고, 과거 대화를 연결하여 참조합니다.
 * "아까 그 동굴 얘기 했잖아" 같은 참조를 지원합니다.
 */
public final class DialogueMemoryReference {
    public static final String STATUS_MEMORY_REF = "dialogue:memory_ref";
    public static final int MAX_CONVERSATION_ENTRIES = 50;
    public static final int MAX_TOPIC_ENTRIES = 20;

    private final Deque<ConversationEntry> conversationHistory = new ArrayDeque<>();
    private final Deque<TopicEntry> topicHistory = new ArrayDeque<>();

    public void recordConversation(String playerMessage, String companionResponse, long gameTick) {
        try {
            String message = playerMessage == null ? "" : playerMessage.trim();
            String response = companionResponse == null ? "" : companionResponse.trim();
            this.conversationHistory.addLast(new ConversationEntry(message, response, gameTick));
            while (this.conversationHistory.size() > MAX_CONVERSATION_ENTRIES) {
                this.conversationHistory.removeFirst();
            }

            String topic = extractTopic(message);
            if (!topic.isBlank()) {
                this.topicHistory.addLast(new TopicEntry(topic, message, gameTick));
                while (this.topicHistory.size() > MAX_TOPIC_ENTRIES) {
                    this.topicHistory.removeFirst();
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueMemoryReference: recordConversation failed", e);
        }
    }

    public Optional<String> findRelevantPastDialogue(String currentMessage) {
        try {
            String normalized = currentMessage == null ? "" : currentMessage.toLowerCase(Locale.ROOT);
            if (normalized.isBlank()) {
                return Optional.empty();
            }

            for (TopicEntry entry : new ArrayList<>(this.topicHistory).reversed()) {
                if (normalized.contains(entry.topic()) || entry.topic().contains(normalized)) {
                    return Optional.of("아까 " + entry.topic() + " 얘기 했잖아.");
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueMemoryReference: findRelevantPastDialogue failed", e);
            return Optional.empty();
        }
    }

    public Optional<String> resolveReference(String referenceText) {
        try {
            String normalized = referenceText == null ? "" : referenceText.toLowerCase(Locale.ROOT);
            if (normalized.contains("아까") || normalized.contains("그때") || normalized.contains("전에")) {
                List<TopicEntry> topics = new ArrayList<>(this.topicHistory);
                if (!topics.isEmpty()) {
                    TopicEntry last = topics.getLast();
                    return Optional.of(last.originalMessage());
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueMemoryReference: resolveReference failed", e);
            return Optional.empty();
        }
    }

    public List<String> getRecentTopics(int count) {
        try {
            List<String> topics = new ArrayList<>();
            List<TopicEntry> entries = new ArrayList<>(this.topicHistory);
            int start = Math.max(0, entries.size() - count);
            for (int i = start; i < entries.size(); i++) {
                topics.add(entries.get(i).topic());
            }
            return List.copyOf(topics);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueMemoryReference: getRecentTopics failed", e);
            return List.of();
        }
    }

    public String linkTopicToLocation(String topic, String location) {
        try {
            String resolvedTopic = topic == null ? "" : topic.trim();
            String resolvedLocation = location == null ? "" : location.trim();
            if (resolvedTopic.isBlank() || resolvedLocation.isBlank()) {
                return STATUS_MEMORY_REF + ":link:empty";
            }
            return STATUS_MEMORY_REF + ":linked:" + resolvedTopic + "@" + resolvedLocation;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialogueMemoryReference: linkTopicToLocation failed", e);
            return STATUS_MEMORY_REF + ":link:error";
        }
    }

    public int conversationCount() {
        return this.conversationHistory.size();
    }

    public Optional<ReferenceReply> buildReferenceReply(String currentMessage) {
        Optional<String> reference = findRelevantPastDialogue(currentMessage);
        if (reference.isEmpty()) {
            return Optional.empty();
        }
        String topic = getRecentTopics(1).stream().findFirst().orElse("memory");
        return Optional.of(new ReferenceReply(reference.get(), STATUS_MEMORY_REF + ":topic=" + topic));
    }

    private String extractTopic(String message) {
        String lower = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (lower.contains("동굴")) return "동굴";
        if (lower.contains("집")) return "집";
        if (lower.contains("다이아")) return "다이아몬드";
        if (lower.contains("전투") || lower.contains("싸")) return "전투";
        if (lower.contains("탐험") || lower.contains("찾")) return "탐험";
        if (lower.contains("농사")) return "농사";
        if (lower.contains("cave")) return "cave";
        if (lower.contains("diamond")) return "diamond";
        if (lower.contains("fight") || lower.contains("combat")) return "combat";
        return "";
    }

    private record ConversationEntry(String playerMessage, String companionResponse, long gameTick) {
    }

    private record TopicEntry(String topic, String originalMessage, long gameTick) {
    }

    public record ReferenceReply(String text, String statusCode) {
    }
}
