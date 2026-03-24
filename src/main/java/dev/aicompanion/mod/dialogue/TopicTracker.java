package dev.aicompanion.mod.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

public final class TopicTracker {
    public static final long TOPIC_DECAY_TICKS = 600L;
    public static final int MAX_TOPIC_HISTORY = 5;
    public static final double TOPIC_SIMILARITY_THRESHOLD = 0.3D;

    private final Deque<String> topicHistory = new ArrayDeque<>();
    private String currentTopic = TopicCategory.OTHER.name();

    public void updateTopic(String playerMessage) {
        this.currentTopic = classifyTopicCategory(playerMessage).name().toLowerCase(Locale.ROOT);
        this.topicHistory.addLast(this.currentTopic);
        while (this.topicHistory.size() > MAX_TOPIC_HISTORY) {
            this.topicHistory.removeFirst();
        }
    }

    public String getCurrentTopic() {
        return this.currentTopic;
    }

    public boolean isTopicChanged(String newMessage) {
        String next = classifyTopicCategory(newMessage).name().toLowerCase(Locale.ROOT);
        return !next.equals(this.currentTopic);
    }

    public TopicCategory classifyTopicCategory(String message) {
        String normalized = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (containsAny(normalized, List.of("싸워", "공격", "전투", "크리퍼"))) {
            return TopicCategory.COMBAT;
        }
        if (containsAny(normalized, List.of("지어", "건축", "집", "블록"))) {
            return TopicCategory.BUILD;
        }
        if (containsAny(normalized, List.of("탐험", "찾아", "동굴", "바이옴"))) {
            return TopicCategory.EXPLORE;
        }
        if (containsAny(normalized, List.of("안녕", "고마워", "미안", "같이"))) {
            return TopicCategory.SOCIAL;
        }
        return TopicCategory.OTHER;
    }

    private boolean containsAny(String value, List<String> markers) {
        return markers.stream().anyMatch(value::contains);
    }

    public enum TopicCategory {
        COMBAT,
        BUILD,
        EXPLORE,
        SOCIAL,
        OTHER
    }
}
