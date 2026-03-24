package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class WardenProximityAlertTest {
    @Test
    void testSculkSensorNearby() {
        assertTrue(WardenProximityAlert.detectWardenSignal(1, 0, BlockPos.ORIGIN).isPresent());
    }

    @Test
    void severityAndEmitCodeReflectShriekerPressure() {
        WardenProximityAlert alert = new WardenProximityAlert();
        WardenProximityAlert.WardenAlert signal = new WardenProximityAlert.WardenAlert(new BlockPos(2, 10, 2), 2, 1, true, 8);

        assertEquals(80, alert.severityScore(signal));
        assertEquals(
            "observation:warden_alert:level=critical:severity=80:sensors=2:shriekers=1:distance=8:retreat=none:path_len=0:path_score=0.0",
            alert.emitAlertCode(signal)
        );
        assertEquals(
            "observation:warden_alert:level=critical:severity=80:sensors=2:shriekers=1:distance=8:retreat=6,10,6:path_len=4:path_score=91.5",
            alert.emitAlertCode(signal, new BlockPos(6, 10, 6), 4, 91.5D)
        );
    }
}
