package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceContextualSpeedTest {
    @Test
    void keepsCasualSpeedInPeacefulContext() {
        VoiceContextualSpeed contextualSpeed = new VoiceContextualSpeed();
        VoiceContextualSpeed.SpeedPlan plan = contextualSpeed.resolve(null, 20, false, true);
        assertEquals(TtsPriorityContext.CASUAL, plan.context());
    }
}
