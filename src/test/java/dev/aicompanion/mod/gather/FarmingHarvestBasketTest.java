package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingHarvestBasketTest {
    @Test
    void testCalculateCapacity() {
        FarmingHarvestBasket basket = new FarmingHarvestBasket();

        assertEquals(320, basket.calculateCapacity(5, 64));
        assertEquals(128, basket.calculateCapacity(2, 0));
    }
}
