package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionFoodConsumerTest {
    @Test void shouldEatWhenLowHealth() {
        assertTrue(CompanionFoodConsumer.shouldEat(30.0));
    }

    @Test void shouldNotEatWhenFullHealth() {
        assertFalse(CompanionFoodConsumer.shouldEat(100.0));
    }

    @Test void criticalThresholdIsLower() {
        assertTrue(CompanionFoodConsumer.isCriticallyHungry(15.0));
        assertFalse(CompanionFoodConsumer.isCriticallyHungry(30.0));
    }

    @Test void goldenAppleHasHighPriority() {
        assertTrue(CompanionFoodConsumer.foodPriority("golden_apple") > CompanionFoodConsumer.foodPriority("bread"));
    }

    @Test void nullFoodReturnsZero() {
        assertEquals(0, CompanionFoodConsumer.foodPriority(null));
    }
}
