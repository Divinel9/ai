package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import org.junit.jupiter.api.Test;

final class VoiceTriggerTest {
    @Test void combatVoiceMatchesPersonality() {
        CombatVoiceTrigger trigger = new CombatVoiceTrigger();
        assertEquals("combat:voice=battle_cry", trigger.onCombatStart(PersonalityType.BRAVE));
        assertEquals("combat:voice=protect_success", trigger.onCombatVictory(PersonalityType.LOYAL));
        assertEquals("combat:voice=wise_retreat", trigger.onCombatRetreat(PersonalityType.CAUTIOUS));
    }

    @Test void boredMumbleRespectsInterval() {
        IdleMumbleController controller = new IdleMumbleController();
        assertTrue(controller.tick(EmotionState.BORED, 300L).isPresent());
        assertFalse(controller.tick(EmotionState.BORED, 350L).isPresent());
        assertFalse(controller.tick(EmotionState.CALM, 600L).isPresent());
    }

    @Test void dangerAndDiscoveryCodesStayStructured() {
        assertEquals("voice:danger_warning:trigger=low_health", new DangerWarningVoice().onAfraid("low_health"));
        assertTrue(new DiscoveryVoice().isNotable("diamond_ore"));
        assertEquals("voice:discovery:block=ancient_debris", new DiscoveryVoice().onDiscovery("block", "ancient_debris"));
    }
}
