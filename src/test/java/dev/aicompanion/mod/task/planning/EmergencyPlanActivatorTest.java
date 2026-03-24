package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class EmergencyPlanActivatorTest {
    @Test
    void testCombatEmergencyActivated() {
        EmergencyPlanActivator activator = new EmergencyPlanActivator();
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);

        activator.activateEmergency(companion, EmergencyPlanActivator.EmergencyType.COMBAT);

        assertEquals(EmergencyPlanActivator.EmergencyType.COMBAT, activator.lastActivationForTest(companion).type());
    }
}
