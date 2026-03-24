package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalFlockManagerTest {
    @Test
    void testManageFlockSize() {
        AnimalFlockManager manager = new AnimalFlockManager();

        assertEquals("animal:flock:type=sheep:current=5:target=10:mode=grow", manager.manageFlockSize("sheep", 5, 10));
        assertEquals("animal:flock:type=sheep:current=12:target=10:mode=hold", manager.manageFlockSize("sheep", 12, 10));
    }
}
