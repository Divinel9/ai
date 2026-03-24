package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DialoguePaceControllerTest {

    static final class DialoguePaceController {
        private long lastMessageTick = -100L;
        private int messagesThisMinute;
        private long minuteStartTick;
        private boolean inCombat;
        private static final int MAX_PER_MINUTE = 10;
        private static final long MIN_INTERVAL_TICKS = 40L;
        private static final long COMBAT_MIN_INTERVAL_TICKS = 100L;

        void setCombatMode(boolean combat) { this.inCombat = combat; }

        boolean canSpeak(long currentTick) {
            long minInterval = inCombat ? COMBAT_MIN_INTERVAL_TICKS : MIN_INTERVAL_TICKS;
            if (currentTick - lastMessageTick < minInterval) {
                return false;
            }
            if (currentTick - minuteStartTick >= 1200L) {
                minuteStartTick = currentTick;
                messagesThisMinute = 0;
            }
            return messagesThisMinute < MAX_PER_MINUTE;
        }

        void recordMessage(long currentTick) {
            lastMessageTick = currentTick;
            messagesThisMinute++;
        }
    }

    @Test
    void respectsMinimumInterval() {
        DialoguePaceController controller = new DialoguePaceController();
        controller.recordMessage(100L);

        assertFalse(controller.canSpeak(120L));
        assertTrue(controller.canSpeak(200L));
    }

    @Test
    void combatModeSuppressesFrequentMessages() {
        DialoguePaceController controller = new DialoguePaceController();
        controller.setCombatMode(true);
        controller.recordMessage(100L);

        assertFalse(controller.canSpeak(150L));
        assertFalse(controller.canSpeak(180L));
        assertTrue(controller.canSpeak(250L));
    }

    @Test
    void perMinuteRateLimit() {
        DialoguePaceController controller = new DialoguePaceController();
        long tick = 0L;

        for (int i = 0; i < 10; i++) {
            assertTrue(controller.canSpeak(tick));
            controller.recordMessage(tick);
            tick += 50L;
        }

        assertFalse(controller.canSpeak(tick));

        tick = 1300L;
        assertTrue(controller.canSpeak(tick));
    }
}
