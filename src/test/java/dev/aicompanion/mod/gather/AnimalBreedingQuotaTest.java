package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalBreedingQuotaTest {
    @Test
    void testSetAndCheckQuota() {
        AnimalBreedingQuota quota = new AnimalBreedingQuota();
        quota.setQuota("sheep", 12);

        assertFalse(quota.isQuotaMet("sheep", 10));
        assertTrue(quota.isQuotaMet("sheep", 12));
    }
}
