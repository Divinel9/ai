package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class GreetingGeneratorTest {
    @Test void testMorningGreeting() { assertEquals("dialogue:greet:morning", new GreetingGenerator().getMorningGreeting()); }
    @Test void testEveningGreeting() { assertEquals("dialogue:greet:evening", new GreetingGenerator().getEveningGreeting()); }
    @Test void testPostCombatGreeting() { assertEquals("dialogue:greet:post_combat", new GreetingGenerator().getPostCombatGreeting()); }
    @Test void testLongAbsenceGreeting() { assertEquals("dialogue:greet:long_absence", new GreetingGenerator().getLongAbsenceGreeting(12000L)); }
}
