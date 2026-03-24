package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SharedMemoryBondTest {
    @Test
    void recordsSharedMemory() {
        SharedMemoryBond bond = new SharedMemoryBond();
        assertEquals(1, bond.record("adventure", "combat", 5).memories().size());
    }
}
