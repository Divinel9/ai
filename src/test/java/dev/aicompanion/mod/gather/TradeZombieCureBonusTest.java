package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeZombieCureBonusTest {
    @Test
    void testCalculateCureBonus() {
        TradeZombieCureBonus bonus = new TradeZombieCureBonus();

        assertEquals(0.5D, bonus.calculateCureBonus("merchant_a", true));
        assertEquals("trade:zombie_cure:merchant=merchant_a:discount=0.50", bonus.emitCode("merchant_a", 0.5D));
    }
}
