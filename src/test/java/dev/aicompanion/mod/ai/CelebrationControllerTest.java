package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CelebrationControllerTest {

    enum ParticleType { HAPPY_VILLAGER, FIREWORK, HEART, TOTEM_OF_UNDYING }

    record CelebrationConfig(String reason, ParticleType particle, int count) {}

    static final class CelebrationController {
        private final List<CelebrationConfig> pending = new ArrayList<>();
        private long lastCelebrationTick = -200L;
        private static final long COOLDOWN_TICKS = 100L;

        boolean trigger(String reason, ParticleType particle, int count, long currentTick) {
            if (currentTick - lastCelebrationTick < COOLDOWN_TICKS) {
                return false;
            }
            pending.add(new CelebrationConfig(reason, particle, count));
            lastCelebrationTick = currentTick;
            return true;
        }

        List<CelebrationConfig> drainPending() {
            List<CelebrationConfig> result = List.copyOf(pending);
            pending.clear();
            return result;
        }

        boolean hasPending() { return !pending.isEmpty(); }
    }

    @Test
    void triggersCelebrationAndDrains() {
        CelebrationController controller = new CelebrationController();

        assertTrue(controller.trigger("boss_killed", ParticleType.FIREWORK, 20, 0L));
        assertTrue(controller.hasPending());

        List<CelebrationConfig> configs = controller.drainPending();
        assertEquals(1, configs.size());
        assertEquals("boss_killed", configs.get(0).reason());
        assertEquals(ParticleType.FIREWORK, configs.get(0).particle());
        assertFalse(controller.hasPending());
    }

    @Test
    void respectsCooldown() {
        CelebrationController controller = new CelebrationController();

        assertTrue(controller.trigger("diamond_found", ParticleType.HAPPY_VILLAGER, 10, 0L));
        assertFalse(controller.trigger("level_up", ParticleType.HEART, 5, 50L));
        assertTrue(controller.trigger("level_up", ParticleType.HEART, 5, 200L));
    }

    @Test
    void particleConfigPreserved() {
        CelebrationController controller = new CelebrationController();
        controller.trigger("totem_event", ParticleType.TOTEM_OF_UNDYING, 30, 0L);

        CelebrationConfig config = controller.drainPending().get(0);
        assertEquals(ParticleType.TOTEM_OF_UNDYING, config.particle());
        assertEquals(30, config.count());
    }
}
