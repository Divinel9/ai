package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingSeedBankTest {
    @Test
    void testDepositWithdrawSeeds() {
        FarmingSeedBank bank = new FarmingSeedBank();

        assertEquals(200, bank.depositSeeds("wheat", 200));
        assertEquals(200, bank.getStored("wheat"));
        assertEquals(56, bank.depositSeeds("wheat", 100));
        assertEquals(40, bank.withdrawSeeds("wheat", 40));
        assertEquals(216, bank.getStored("wheat"));
    }
}
