package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CompanionInteractionRuntimeTest {
    @Test
    void detectsCompanionAddressInKorean() {
        assertTrue(CompanionInteractionRuntime.looksLikeCompanionAddress("동료야 따라와"));
        assertTrue(CompanionInteractionRuntime.looksLikeCompanionAddress("컴패니언 상태 말해줘"));
        assertTrue(CompanionInteractionRuntime.looksLikeCompanionAddress("인벤 보여줘"));
    }

    @Test
    void ignoresOrdinaryChatWithoutCompanionCue() {
        assertFalse(CompanionInteractionRuntime.looksLikeCompanionAddress("오늘 동굴이 조용하네"));
        assertFalse(CompanionInteractionRuntime.looksLikeCompanionAddress("밤이 되기 전에 집으로 가자"));
    }
}