package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalExoticHandlerTest {
    @Test
    void testHandleExoticAnimal() {
        AnimalExoticHandler handler = new AnimalExoticHandler();

        assertEquals("animal:exotic:type=panda:strategy=bamboo_supply", handler.handleExoticAnimal("panda"));
        assertEquals("animal:exotic:type=animal:strategy=observe", handler.handleExoticAnimal(null));
    }
}
