package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class VoiceCooldownPolicyTest {
    @Test void combatCooldownValue() { assertEquals(800L, new VoiceCooldownPolicy().getCooldownMs(TtsPriorityContext.COMBAT)); }
    @Test void normalCooldownValue() { assertEquals(1600L, new VoiceCooldownPolicy().getCooldownMs(TtsPriorityContext.NORMAL)); }
    @Test void cooldownCheck() { VoiceCooldownPolicy p = new VoiceCooldownPolicy(); UUID id = UUID.randomUUID(); p.recordReply(id, 1000L); assertTrue(p.isOnCooldown(id, TtsPriorityContext.NORMAL, 1500L)); assertFalse(p.isOnCooldown(id, TtsPriorityContext.NORMAL, 3000L)); }
}
