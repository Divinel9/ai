package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.combat.strategy.CombatCommunication;
import org.junit.jupiter.api.Test;

final class CombatCommunicationTest {
    @Test void testStatusReports() {
        CombatCommunication communication = new CombatCommunication();
        assertEquals("combat:status:engaging", communication.reportCombatStatus(CombatCommunication.CombatState.ENGAGING));
        assertEquals("combat:status:retreating", communication.reportCombatStatus(CombatCommunication.CombatState.RETREATING));
        assertEquals("combat:status:need_help", communication.reportCombatStatus(CombatCommunication.CombatState.NEED_HELP));
        assertEquals("combat:status:all_clear", communication.reportCombatStatus(CombatCommunication.CombatState.ALL_CLEAR));
    }
}
