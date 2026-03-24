package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class QuantitativeAnswerBuilderTest {
    @Test void inventoryCount() { assertEquals("dialogue:quantity:iron_ingot:15", QuantitativeAnswerBuilder.buildInventoryCount("iron_ingot", 15)); }
    @Test void healthReport() { assertEquals("dialogue:health_report:14.0:20.0", QuantitativeAnswerBuilder.buildHealthReport(14f, 20f)); }
    @Test void distanceReport() { assertEquals("dialogue:distance_report:25.5", QuantitativeAnswerBuilder.buildDistanceReport(25.5)); }
}
