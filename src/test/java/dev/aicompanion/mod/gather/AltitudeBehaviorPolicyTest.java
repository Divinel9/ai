package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AltitudeBehaviorPolicyTest {

    @Test
    void negativeYIsDeepMining() {
        assertEquals("env:altitude:deep_mining", AltitudeBehaviorPolicy.classify(-20));
    }

    @Test
    void highYWarnsAboutFalls() {
        assertEquals("env:altitude:fall_danger", AltitudeBehaviorPolicy.classify(120));
    }

    @Test
    void middleYIsNormal() {
        assertEquals("env:altitude:normal", AltitudeBehaviorPolicy.classify(64));
    }

    @Test
    void altitudeBehaviorAddsFallAndLavaCaution() {
        assertEquals("altitude.fall_caution", AltitudeBehaviorPolicy.getAltitudeBehavior(140));
        assertEquals("altitude.lava_caution", AltitudeBehaviorPolicy.getAltitudeBehavior(8));
        assertEquals("altitude.normal", AltitudeBehaviorPolicy.getAltitudeBehavior(70));
    }
}
