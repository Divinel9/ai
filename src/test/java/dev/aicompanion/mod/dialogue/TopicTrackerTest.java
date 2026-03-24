package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TopicTrackerTest {
    @Test
    void testTopicUpdate() {
        TopicTracker tracker = new TopicTracker();
        tracker.updateTopic("같이 전투하자");
        assertEquals("combat", tracker.getCurrentTopic());
    }

    @Test
    void testTopicChangeDetection() {
        TopicTracker tracker = new TopicTracker();
        tracker.updateTopic("같이 전투하자");
        assertTrue(tracker.isTopicChanged("집을 지어줘"));
    }

    @Test
    void testTopicCategoryClassification() {
        assertEquals(TopicTracker.TopicCategory.EXPLORE, new TopicTracker().classifyTopicCategory("동굴을 탐험하자"));
    }
}
