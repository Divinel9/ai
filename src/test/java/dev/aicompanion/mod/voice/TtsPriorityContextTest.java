package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TtsPriorityContextTest {
    @Test
    void combatContextHasTightestHardLimit() {
        assertEquals(36, TtsPriorityContext.COMBAT.hardLimit());
    }

    @Test
    void combatContextShortensLongReplyToContextLimit() {
        String text = "전투 중이라 길게 말할 필요는 없고 지금은 아주 짧고 빠르게 핵심만 전달해야 해서 답변 길이가 잘려야 한다";

        String shortened = RoutedVoiceSystem.shortenForSpeechWithContextForTest(text, false, TtsPriorityContext.COMBAT);

        assertTrue(shortened.length() <= 36);
    }

    @Test
    void casualContextKeepsReplyUnderItsBudget() {
        String text = "평상시라서 이 정도 길이의 응답은 충분히 자연스럽고 그대로 읽어도 된다";

        String shortened = RoutedVoiceSystem.shortenForSpeechWithContextForTest(text, false, TtsPriorityContext.CASUAL);

        assertEquals(text, shortened);
    }
}
