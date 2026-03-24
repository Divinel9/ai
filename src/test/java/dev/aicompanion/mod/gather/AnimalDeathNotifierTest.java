package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalDeathNotifierTest {
    @Test
    void testNotifyDeath() {
        AnimalDeathNotifier notifier = new AnimalDeathNotifier();

        assertEquals("animal.death.notify:id=cow-1:cause=fall:tick=3200", notifier.notifyDeath("cow-1", "fall", 3_200L));
    }
}
