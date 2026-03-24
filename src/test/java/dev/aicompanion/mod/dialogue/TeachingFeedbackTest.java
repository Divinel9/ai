package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class TeachingFeedbackTest {
    @Test
    void summarizesStableSuccessAfterRepeatedAttempts() {
        TeachingFeedback feedback = new TeachingFeedback();
        feedback.acknowledgeTeaching("keep shield up", SocialStyle.ADAPTIVE);
        TeachingFeedback.FeedbackSummary summary = feedback.generateFeedbackSummary(
            "keep shield up",
            true,
            3,
            SocialStyle.ADAPTIVE
        );
        assertTrue(summary.applied());
        assertEquals("stable", summary.masteryLevel());
    }
}
