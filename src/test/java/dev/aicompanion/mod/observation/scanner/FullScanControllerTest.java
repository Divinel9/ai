package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FullScanControllerTest {
    private final FullScanController controller = new FullScanController();

    @Test
    void canScanAfterCooldown() {
        assertTrue(controller.canScan(21L, 0L));
    }

    @Test
    void cannotScanBeforeCooldown() {
        assertFalse(controller.canScan(10L, 0L));
    }

    @Test
    void scanResultIsCreatedAndCached() {
        FullScanController.ScanResult first = controller.scan(new BlockPos(1, 64, 1), 8);
        FullScanController.ScanResult second = controller.scan(new BlockPos(1, 64, 1), 8);
        assertEquals(first, second);
    }

    @Test
    void sectorScanProducesEightSectorsAndStructuredStatus() {
        FullScanController.SectorScanResult result = controller.scanSectors(
            new BlockPos(0, 64, 0),
            Map.of(new BlockPos(0, 64, -2), "stone", new BlockPos(2, 64, 0), "dirt"),
            Map.of(new BlockPos(1, 64, -1), "zombie", new BlockPos(-1, 64, 1), "cow"),
            10L
        );

        assertEquals(8, result.sectors().size());
        assertEquals("observation:scan_complete:sectors=8:threats=2", controller.emitSectorScanCode(result));
    }

    @Test
    void scannerFailureIsIsolated() {
        Map<BlockPos, String> brokenBlocks = new java.util.AbstractMap<>() {
            @Override
            public java.util.Set<Entry<BlockPos, String>> entrySet() {
                throw new IllegalStateException("broken");
            }
        };
        FullScanController.ScanResult result = controller.scan(new BlockPos(0, 64, 0), 8, brokenBlocks, java.util.List.of(), 10L);
        assertEquals(0, result.blocks().size());
        assertTrue(controller.shouldAttemptRecovery("full_scan", 610L));
    }
}
