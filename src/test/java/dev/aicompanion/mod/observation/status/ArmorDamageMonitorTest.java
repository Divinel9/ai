package dev.aicompanion.mod.observation.status;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ArmorDamageMonitorTest {
    @Test
    void testCriticalArmorWarning() {
        ArmorDamageMonitor.ArmorReport report = ArmorDamageMonitor.monitorArmor(
            List.of(new ArmorDamageMonitor.ArmorPieceStatus("iron_chestplate", 6, 5, true)));
        assertTrue(report.critical());
    }
}
