package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AutoBoredomExpressorTest {
    @Test
    void testLongIdleBoredom() {
        String boredom = new AutoBoredomExpressor().expressBoredom(2400L, 0.8f).orElseThrow();

        assertEquals("autonomy:boredom:level=high:idle=2400", boredom);
    }
}
